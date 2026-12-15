package com.pradeep.ecommerce.notification;

import java.math.BigDecimal;

public class OrderConfirmationEvent {

    private final Long orderId;
    private final String recipientEmail;
    private final BigDecimal totalAmount;

    public OrderConfirmationEvent(Long orderId, String recipientEmail, BigDecimal totalAmount) {
        this.orderId = orderId;
        this.recipientEmail = recipientEmail;
        this.totalAmount = totalAmount;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}
