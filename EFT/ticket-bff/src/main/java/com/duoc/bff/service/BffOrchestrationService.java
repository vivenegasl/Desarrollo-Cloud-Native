package com.duoc.bff.service;

import com.duoc.bff.config.RabbitMQConfig;
import com.duoc.bff.dto.EventSummaryDto;
import com.duoc.bff.dto.PurchaseOrderMessage;
import com.duoc.bff.dto.PurchaseSummaryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class BffOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(BffOrchestrationService.class);

    private final RestClient backendClient;
    private final RabbitTemplate rabbitTemplate;

    public BffOrchestrationService(RestClient backendClient, RabbitTemplate rabbitTemplate) {
        this.backendClient = backendClient;
        this.rabbitTemplate = rabbitTemplate;
    }

    public List<EventSummaryDto> getAvailableEvents(String bearerToken) {
        return backendClient.get()
                .uri("/api/v1/events")
                .header("Authorization", bearerToken)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    public EventSummaryDto createEvent(Map<String, Object> eventRequest, String bearerToken) {
        return backendClient.post()
                .uri("/api/v1/events")
                .header("Authorization", bearerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(eventRequest)
                .retrieve()
                .body(EventSummaryDto.class);
    }

    public PurchaseSummaryResponse calculatePurchaseSummary(String eventCode, int quantity, String bearerToken) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad de entradas debe ser mayor a cero.");
        }
        EventSummaryDto event = backendClient.get()
                .uri("/api/v1/events/{eventCode}", eventCode)
                .header("Authorization", bearerToken)
                .retrieve()
                .body(EventSummaryDto.class);

        if (event == null) {
            throw new IllegalArgumentException("No se encontró el evento: " + eventCode);
        }

        BigDecimal unitPrice = event.getBasePrice();
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(quantity));

        PurchaseSummaryResponse summary = new PurchaseSummaryResponse();
        summary.setEventCode(event.getEventCode());
        summary.setEventName(event.getName());
        summary.setDescription(event.getDescription());
        summary.setVenue(event.getVenue());
        summary.setEventDate(event.getEventDate());
        summary.setQuantity(quantity);
        summary.setUnitPrice(unitPrice);
        summary.setTotalPrice(total);
        summary.setAvailableCapacity(event.getAvailableCapacity());
        return summary;
    }

    /**
     * Endpoint 1 de Colas en BFF: Produce la orden de compra de entradas hacia RabbitMQ.
     */
    public PurchaseOrderMessage producePurchaseOrder(PurchaseOrderMessage order, String bearerToken) {
        // Enriquecer con datos reales del evento desde el microservicio Backend si existe
        try {
            PurchaseSummaryResponse summary = calculatePurchaseSummary(order.getEventCode(), order.getQuantity(), bearerToken);
            if (summary.getAvailableCapacity() != null && order.getQuantity() > summary.getAvailableCapacity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Cupos insuficientes para el evento '" + summary.getEventName()
                                + "'. Solicitados: " + order.getQuantity() + ", disponibles: " + summary.getAvailableCapacity());
            }
            order.setEventName(summary.getEventName());
            order.setVenue(summary.getVenue());
            order.setEventDate(summary.getEventDate());
            order.setUnitPrice(summary.getUnitPrice());
            order.setTotalAmount(summary.getTotalPrice());
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception ex) {
            log.warn("No se pudo enriquecer evento desde backend ({}), usando datos recibidos", ex.getMessage());
            if (order.getUnitPrice() != null && order.getQuantity() != null) {
                order.setTotalAmount(order.getUnitPrice().multiply(BigDecimal.valueOf(order.getQuantity())));
            }
        }

        if (order.isSimulateError()) {
            order.setErrorDetail("Fallo simulado en orden BFF -> Enrutada a cola de errores");
            rabbitTemplate.convertAndSend(RabbitMQConfig.ORDERS_DLX, RabbitMQConfig.ORDERS_ERROR_ROUTING_KEY, order);
            return order;
        }

        rabbitTemplate.convertAndSend(RabbitMQConfig.ORDERS_EXCHANGE, RabbitMQConfig.ORDERS_ROUTING_KEY, order);
        log.info("[BFF -> RabbitMQ] Orden {} producida en cola {} ({} entradas, total ${})",
                order.getOrderCode(), RabbitMQConfig.ORDERS_QUEUE, order.getQuantity(), order.getTotalAmount());
        return order;
    }

    /**
     * Endpoint 2 de Colas en BFF: Consume mensajes de la cola RabbitMQ y orquesta la emisión en Backend + S3 + Oracle.
     */
    public List<Map<String, Object>> consumeAndProcessOrders(int maxMessages, String bearerToken) {
        List<Map<String, Object>> processedOrders = new ArrayList<>();
        for (int i = 0; i < maxMessages; i++) {
            Object raw = rabbitTemplate.receiveAndConvert(RabbitMQConfig.ORDERS_QUEUE);
            if (raw == null) {
                break;
            }
            if (raw instanceof PurchaseOrderMessage order) {
                try {
                    Map<String, Object> backendResult = backendClient.post()
                            .uri("/api/v1/orders/process")
                            .header("Authorization", bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(order)
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {});
                    if (backendResult != null) {
                        processedOrders.add(backendResult);
                    }
                } catch (Exception ex) {
                    log.error("[BFF Consume] Error procesando orden {} en backend: {}", order.getOrderCode(), ex.getMessage());
                    order.setErrorDetail(ex.getMessage());
                    rabbitTemplate.convertAndSend(RabbitMQConfig.ORDERS_DLX, RabbitMQConfig.ORDERS_ERROR_ROUTING_KEY, order);
                }
            }
        }
        return processedOrders;
    }
}
