package com.duoc.ticketflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA mapeada a una tabla distinta en Oracle Cloud (TICKET_QUEUE_CONSUMED_S3)
 * para persistir los mensajes consumidos desde la Cola 1 (RabbitMQ).
 */
@Entity
@Table(name = "ticket_queue_consumed_s3", indexes = {
        @Index(name = "idx_s3_queue_ticket", columnList = "ticketCode"),
        @Index(name = "idx_s3_queue_event", columnList = "eventCode"),
        @Index(name = "idx_s3_queue_status", columnList = "processingStatus")
})
public class TicketQueueRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String messageId;

    @Column(nullable = false, length = 64)
    private String ticketCode;

    @Column(nullable = false, length = 64)
    private String eventCode;

    @Column(nullable = false, length = 100)
    private String userId;

    @Column(length = 150)
    private String attendeeName;

    @Column(length = 150)
    private String attendeeEmail;

    @Column(nullable = false, length = 40)
    private String operationType;

    @Column(nullable = false, length = 80)
    private String queueName;

    @Column(nullable = false, length = 40)
    private String processingStatus;

    @Lob
    @Column(nullable = false)
    private String payloadJson;

    @Column(length = 120)
    private String consumedBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime consumedAt;

    public TicketQueueRecord() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.consumedAt == null) {
            this.consumedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String ticketCode) { this.ticketCode = ticketCode; }

    public String getEventCode() { return eventCode; }
    public void setEventCode(String eventCode) { this.eventCode = eventCode; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAttendeeName() { return attendeeName; }
    public void setAttendeeName(String attendeeName) { this.attendeeName = attendeeName; }

    public String getAttendeeEmail() { return attendeeEmail; }
    public void setAttendeeEmail(String attendeeEmail) { this.attendeeEmail = attendeeEmail; }

    public String getOperationType() { return operationType; }
    public void setOperationType(String operationType) { this.operationType = operationType; }

    public String getQueueName() { return queueName; }
    public void setQueueName(String queueName) { this.queueName = queueName; }

    public String getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(String processingStatus) { this.processingStatus = processingStatus; }

    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }

    public String getConsumedBy() { return consumedBy; }
    public void setConsumedBy(String consumedBy) { this.consumedBy = consumedBy; }

    public LocalDateTime getConsumedAt() { return consumedAt; }
    public void setConsumedAt(LocalDateTime consumedAt) { this.consumedAt = consumedAt; }
}
