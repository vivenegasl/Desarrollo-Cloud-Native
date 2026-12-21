package com.duoc.ticketflow.controller;

import com.duoc.ticketflow.dto.ApiMessageResponse;
import com.duoc.ticketflow.dto.QueueConsumeResponse;
import com.duoc.ticketflow.dto.TicketQueueMessage;
import com.duoc.ticketflow.messaging.TicketQueueConsumer;
import com.duoc.ticketflow.messaging.TicketQueueProducer;
import com.duoc.ticketflow.model.TicketQueueRecord;
import com.duoc.ticketflow.repository.TicketQueueRecordRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/queue")
@Tag(name = "Colas RabbitMQ & Oracle Cloud", description = "Endpoints para producir/consumir mensajes de Cola 1, consultar Cola 2 (Errores) y persistir en tabla nueva de Oracle Cloud")
public class QueueController {

    private final TicketQueueConsumer queueConsumer;
    private final TicketQueueProducer queueProducer;
    private final TicketQueueRecordRepository queueRecordRepository;

    public QueueController(TicketQueueConsumer queueConsumer,
                           TicketQueueProducer queueProducer,
                           TicketQueueRecordRepository queueRecordRepository) {
        this.queueConsumer = queueConsumer;
        this.queueProducer = queueProducer;
        this.queueRecordRepository = queueRecordRepository;
    }

    @PostMapping("/consume")
    @Operation(summary = "Consumir mensajes de Cola 1 y guardar en Oracle Cloud",
            description = "Consume mensajes pendientes de tickets.queue (Cola 1) y los guarda en la tabla nueva TICKET_QUEUE_CONSUMED_S3 de Oracle Cloud. Si un mensaje falla, lo enruta a tickets.error.queue (Cola 2).")
    public ResponseEntity<QueueConsumeResponse> consumeMainQueue(
            @RequestParam(defaultValue = "50") int maxMessages,
            @AuthenticationPrincipal Jwt jwt) {
        String consumedBy = jwt != null ? jwt.getSubject() : "SYSTEM";
        QueueConsumeResponse response = queueConsumer.consumeQueue1AndPersistToOracle(consumedBy, maxMessages);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/records")
    @Operation(summary = "Listar registros persistidos desde Cola 1 en Oracle Cloud",
            description = "Devuelve los registros guardados en la tabla distinta TICKET_QUEUE_CONSUMED_S3.")
    public ResponseEntity<List<TicketQueueRecord>> getConsumedRecords(
            @RequestParam(required = false) String eventCode) {
        if (eventCode != null && !eventCode.isBlank()) {
            return ResponseEntity.ok(queueRecordRepository.findByEventCodeOrderByConsumedAtDesc(eventCode));
        }
        return ResponseEntity.ok(queueRecordRepository.findAll());
    }

    @PostMapping("/send")
    @Operation(summary = "Enviar mensaje de prueba a Cola 1 (o Cola 2 si simulateError=true)",
            description = "Permite enviar un payload de ticket directamente a RabbitMQ para pruebas de flujo exitoso y flujo de error hacia DLQ.")
    public ResponseEntity<ApiMessageResponse> sendMessageToQueue(@RequestBody TicketQueueMessage message) {
        String targetQueue = queueProducer.sendToMainQueue(message);
        return ResponseEntity.ok(ApiMessageResponse.ok(
                "Mensaje " + message.getMessageId() + " enviado a la cola: " + targetQueue,
                message));
    }

    @GetMapping("/errors")
    @Operation(summary = "Consumir mensajes fallidos desde Cola 2 (tickets.error.queue)",
            description = "Recupera los mensajes con error almacenados en la Cola 2 (DLQ).")
    public ResponseEntity<List<TicketQueueMessage>> getErrorQueueMessages(
            @RequestParam(defaultValue = "20") int maxMessages) {
        return ResponseEntity.ok(queueConsumer.consumeErrorQueue(maxMessages));
    }
}
