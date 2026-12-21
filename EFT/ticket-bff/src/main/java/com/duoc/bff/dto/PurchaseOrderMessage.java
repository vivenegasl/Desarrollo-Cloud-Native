package com.duoc.bff.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class PurchaseOrderMessage {

    private String messageId;
    private String orderCode;
    @NotBlank(message = "El código de evento es obligatorio")
    private String eventCode;
    private String eventName;
    private String venue;
    private LocalDateTime eventDate;
    private String userId;
    private String buyerName;
    private String buyerEmail;
    @NotNull(message = "La cantidad de entradas es obligatoria")
    @Min(value = 1, message = "Debe seleccionar al menos 1 entrada")
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;
    private String category = "VIP";
    private boolean simulateError = false;
    private String errorDetail;
    private LocalDateTime timestamp;

    public PurchaseOrderMessage() {
        this.messageId = "BFF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.orderCode = "ORD-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.timestamp = LocalDateTime.now();
    }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public String getEventCode() { return eventCode; }
    public void setEventCode(String eventCode) { this.eventCode = eventCode; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public LocalDateTime getEventDate() { return eventDate; }
    public void setEventDate(LocalDateTime eventDate) { this.eventDate = eventDate; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getBuyerName() { return buyerName; }
    public void setBuyerName(String buyerName) { this.buyerName = buyerName; }
    public String getBuyerEmail() { return buyerEmail; }
    public void setBuyerEmail(String buyerEmail) { this.buyerEmail = buyerEmail; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public boolean isSimulateError() { return simulateError; }
    public void setSimulateError(boolean simulateError) { this.simulateError = simulateError; }
    public String getErrorDetail() { return errorDetail; }
    public void setErrorDetail(String errorDetail) { this.errorDetail = errorDetail; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
