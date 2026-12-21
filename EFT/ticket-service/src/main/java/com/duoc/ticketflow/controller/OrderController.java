package com.duoc.ticketflow.controller;

import com.duoc.ticketflow.dto.CreateTicketRequest;
import com.duoc.ticketflow.dto.TicketResponse;
import com.duoc.ticketflow.exception.InsufficientCapacityException;
import com.duoc.ticketflow.model.Event;
import com.duoc.ticketflow.model.PurchaseOrder;
import com.duoc.ticketflow.model.TicketCategory;
import com.duoc.ticketflow.repository.EventRepository;
import com.duoc.ticketflow.repository.PurchaseOrderRepository;
import com.duoc.ticketflow.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Órdenes de Compra (EFT)", description = "Procesamiento de órdenes orquestadas por el BFF hacia Oracle Cloud y Amazon S3")
public class OrderController {

    private final PurchaseOrderRepository orderRepository;
    private final EventRepository eventRepository;
    private final TicketService ticketService;

    public OrderController(PurchaseOrderRepository orderRepository,
                           EventRepository eventRepository,
                           TicketService ticketService) {
        this.orderRepository = orderRepository;
        this.eventRepository = eventRepository;
        this.ticketService = ticketService;
    }

    @PostMapping("/process")
    @Transactional
    @Operation(summary = "Procesar orden consumida desde RabbitMQ por el BFF",
            description = "Guarda la orden en Oracle Cloud con idempotencia, valida cupos (409 Conflict si no hay disponibilidad) y emite los tickets PDF/QR en Amazon S3.")
    public ResponseEntity<Map<String, Object>> processOrder(@RequestBody Map<String, Object> payload) {
        String orderCode = String.valueOf(payload.getOrDefault("orderCode", "ORD-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()));
        String eventCode = String.valueOf(payload.get("eventCode"));
        String userId = String.valueOf(payload.getOrDefault("userId", "usr-frontend"));
        String buyerName = String.valueOf(payload.getOrDefault("buyerName", "Cliente TicketFlow"));
        String buyerEmail = String.valueOf(payload.getOrDefault("buyerEmail", "cliente@duocuc.cl"));
        int quantity = Integer.parseInt(String.valueOf(payload.getOrDefault("quantity", 1)));

        // Control de idempotencia: evitar duplicar tickets si el mensaje es reintentado
        Optional<PurchaseOrder> existingOrder = orderRepository.findByOrderCode(orderCode);
        if (existingOrder.isPresent()) {
            Map<String, Object> idempotentResp = new LinkedHashMap<>();
            idempotentResp.put("order", existingOrder.get());
            idempotentResp.put("idempotentReplay", true);
            idempotentResp.put("ticketsGenerated", List.of());
            return ResponseEntity.ok(idempotentResp);
        }

        Event event = eventRepository.findByEventCode(eventCode)
                .orElseThrow(() -> new IllegalArgumentException("Evento no encontrado: " + eventCode));

        if (event.getAvailableCapacity() < quantity) {
            throw new InsufficientCapacityException("Cupos insuficientes para el evento '" + event.getName()
                    + "'. Solicitados: " + quantity + ", disponibles: " + event.getAvailableCapacity());
        }

        BigDecimal unitPrice = event.getBasePrice();
        BigDecimal totalAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));

        List<TicketResponse> generatedTickets = new ArrayList<>();
        for (int i = 1; i <= quantity; i++) {
            CreateTicketRequest req = new CreateTicketRequest(
                    eventCode,
                    userId,
                    buyerName,
                    buyerEmail,
                    "EFT-" + orderCode.substring(Math.max(0, orderCode.length() - 4)) + "-" + i,
                    TicketCategory.VIP,
                    unitPrice
            );
            generatedTickets.add(ticketService.generateTicket(req));
        }

        PurchaseOrder order = new PurchaseOrder();
        order.setOrderCode(orderCode);
        order.setEventCode(eventCode);
        order.setEventName(event.getName());
        order.setUserId(userId);
        order.setBuyerName(buyerName);
        order.setBuyerEmail(buyerEmail);
        order.setQuantity(quantity);
        order.setUnitPrice(unitPrice);
        order.setTotalAmount(totalAmount);
        order.setStatus("COMPLETED");
        order.setS3ReceiptKey(generatedTickets.isEmpty() ? null : generatedTickets.get(0).getS3Key());
        PurchaseOrder saved = orderRepository.save(order);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("order", saved);
        resp.put("ticketsGenerated", generatedTickets);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @GetMapping
    @Operation(summary = "Listar todas las órdenes de compra registradas")
    public ResponseEntity<List<PurchaseOrder>> listOrders(@RequestParam(required = false) String userId) {
        if (userId != null && !userId.isBlank()) {
            return ResponseEntity.ok(orderRepository.findByUserIdOrderByCreatedAtDesc(userId));
        }
        return ResponseEntity.ok(orderRepository.findAll());
    }
}
