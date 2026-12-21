package com.duoc.ticketflow.messaging;

import com.duoc.ticketflow.config.RabbitMQConfig;
import com.duoc.ticketflow.dto.QueueConsumeResponse;
import com.duoc.ticketflow.dto.TicketQueueMessage;
import com.duoc.ticketflow.model.TicketQueueRecord;
import com.duoc.ticketflow.repository.TicketQueueRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
public class TicketQueueConsumer {

    private static final Logger log = LoggerFactory.getLogger(TicketQueueConsumer.class);

    private final RabbitTemplate rabbitTemplate;
    private final TicketQueueRecordRepository queueRecordRepository;
    private final TicketQueueProducer queueProducer;
    private final ObjectMapper objectMapper;

    public TicketQueueConsumer(RabbitTemplate rabbitTemplate,
                               TicketQueueRecordRepository queueRecordRepository,
                               TicketQueueProducer queueProducer) {
        this.rabbitTemplate = rabbitTemplate;
        this.queueRecordRepository = queueRecordRepository;
        this.queueProducer = queueProducer;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * Endpoint adicional: consume todos los mensajes disponibles en la Cola 1 (tickets.queue)
     * y los persiste en Oracle Cloud en la tabla distinta TICKET_QUEUE_CONSUMED_S3.
     * Si un mensaje contiene un error, lo enruta a la Cola 2 (tickets.error.queue).
     */
    @Transactional
    public QueueConsumeResponse consumeQueue1AndPersistToOracle(String consumedBy, int maxMessages) {
        List<TicketQueueRecord> savedRecords = new ArrayList<>();
        List<TicketQueueMessage> errorMessages = new ArrayList<>();

        int processed = 0;
        while (processed < maxMessages) {
            Object raw = rabbitTemplate.receiveAndConvert(RabbitMQConfig.TICKETS_QUEUE);
            if (raw == null) {
                break;
            }
            processed++;

            if (!(raw instanceof TicketQueueMessage msg)) {
                log.warn("[RabbitMQ Cola 1] Mensaje recibido con formato inesperado: {}", raw);
                continue;
            }

            try {
                if (msg.isSimulateError() || msg.getTicketCode() == null || msg.getEventCode() == null) {
                    throw new IllegalStateException("Validación fallida al consumir desde Cola 1: mensaje marcado con error o incompleto");
                }

                if (!queueRecordRepository.existsByMessageId(msg.getMessageId())) {
                    TicketQueueRecord record = new TicketQueueRecord();
                    record.setMessageId(msg.getMessageId());
                    record.setTicketCode(msg.getTicketCode());
                    record.setEventCode(msg.getEventCode());
                    record.setUserId(msg.getUserId() != null ? msg.getUserId() : "unknown");
                    record.setAttendeeName(msg.getAttendeeName());
                    record.setAttendeeEmail(msg.getAttendeeEmail());
                    record.setOperationType(msg.getOperationType() != null ? msg.getOperationType() : "TICKET_EVENT");
                    record.setQueueName(RabbitMQConfig.TICKETS_QUEUE);
                    record.setProcessingStatus("PERSISTED_ORACLE");
                    record.setPayloadJson(objectMapper.writeValueAsString(msg));
                    record.setConsumedBy(consumedBy);

                    savedRecords.add(queueRecordRepository.save(record));
                    log.info("[Oracle DB] Mensaje {} de Cola 1 guardado en tabla TICKET_QUEUE_CONSUMED_S3", msg.getMessageId());
                }
            } catch (Exception ex) {
                log.error("[RabbitMQ Cola 1 -> Cola 2] Fallo procesando mensaje {}: {}. Enviando a Cola 2...",
                        msg.getMessageId(), ex.getMessage());
                msg.setErrorDetail(ex.getMessage());
                queueProducer.sendToErrorQueue(msg);
                errorMessages.add(msg);
            }
        }

        QueueConsumeResponse response = new QueueConsumeResponse();
        response.setConsumedCount(savedRecords.size());
        response.setFailedRoutedToErrorQueueCount(errorMessages.size());
        response.setSourceQueue(RabbitMQConfig.TICKETS_QUEUE);
        response.setErrorQueue(RabbitMQConfig.ERROR_QUEUE);
        response.setTargetDatabaseTable("TICKET_QUEUE_CONSUMED_S3");
        response.setSavedRecords(savedRecords);
        response.setErrorMessages(errorMessages);
        return response;
    }

    /**
     * Inspecciona y consume mensajes de la Cola 2 (tickets.error.queue) para monitoreo y auditoría.
     */
    public List<TicketQueueMessage> consumeErrorQueue(int maxMessages) {
        List<TicketQueueMessage> errors = new ArrayList<>();
        for (int i = 0; i < maxMessages; i++) {
            Object raw = rabbitTemplate.receiveAndConvert(RabbitMQConfig.ERROR_QUEUE);
            if (raw == null) {
                break;
            }
            if (raw instanceof TicketQueueMessage msg) {
                errors.add(msg);
            }
        }
        return errors;
    }
}
