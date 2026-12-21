package com.duoc.bff.controller;

import com.duoc.bff.config.RabbitMQConfig;
import com.duoc.bff.dto.PurchaseOrderMessage;
import com.duoc.bff.service.BffOrchestrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bff/queues")
@Tag(name = "BFF - Orquestación de Colas RabbitMQ", description = "Endpoints mínimos requeridos para producir y consumir mensajes en RabbitMQ desde el BFF")
public class BffQueueController {

    private final BffOrchestrationService orchestrationService;

    public BffQueueController(BffOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    @PostMapping("/produce")
    @Operation(summary = "Endpoint 1 (Producir mensaje): Encolar orden de compra de entradas en RabbitMQ")
    public ResponseEntity<Map<String, Object>> produceOrderMessage(
            @Valid @RequestBody PurchaseOrderMessage order,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @AuthenticationPrincipal Jwt jwt) {

        if (order.getUserId() == null || order.getUserId().isBlank()) {
            order.setUserId(jwt != null ? jwt.getSubject() : "usr-frontend");
        }
        if (order.getBuyerName() == null || order.getBuyerName().isBlank()) {
            String name = jwt != null ? jwt.getClaimAsString("name") : null;
            order.setBuyerName(name != null ? name : "Cliente TicketFlow");
        }
        if (order.getBuyerEmail() == null || order.getBuyerEmail().isBlank()) {
            String email = jwt != null ? jwt.getClaimAsString("email") : null;
            order.setBuyerEmail(email != null ? email : "cliente@duocuc.cl");
        }

        PurchaseOrderMessage queued = orchestrationService.producePurchaseOrder(order, authorization);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", queued.isSimulateError() ? "ROUTED_TO_ERROR_QUEUE" : "ENQUEUED");
        response.put("queue", queued.isSimulateError() ? RabbitMQConfig.ORDERS_ERROR_QUEUE : RabbitMQConfig.ORDERS_QUEUE);
        response.put("messageId", queued.getMessageId());
        response.put("orderCode", queued.getOrderCode());
        response.put("eventCode", queued.getEventCode());
        response.put("quantity", queued.getQuantity());
        response.put("unitPrice", queued.getUnitPrice());
        response.put("totalAmount", queued.getTotalAmount());
        response.put("order", queued);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/consume")
    @Operation(summary = "Endpoint 2 (Consumir mensaje): Consumir mensajes de RabbitMQ y orquestar persistencia en Backend/Oracle/S3")
    public ResponseEntity<Map<String, Object>> consumeOrdersFromQueue(
            @RequestParam(defaultValue = "20") int maxMessages,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        List<Map<String, Object>> processed = orchestrationService.consumeAndProcessOrders(maxMessages, authorization);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("sourceQueue", RabbitMQConfig.ORDERS_QUEUE);
        response.put("processedCount", processed.size());
        response.put("processedOrders", processed);
        return ResponseEntity.ok(response);
    }
}
