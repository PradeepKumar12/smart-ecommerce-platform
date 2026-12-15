package com.pradeep.ecommerce.notification;

import java.math.BigDecimal;

public class PaymentFailedEvent {

    private final Long orderId;
    private final String recipientEmail;
    private final BigDecimal amount;
    private final String failureReason;

    public PaymentFailedEvent(Long orderId, String recipientEmail, BigDecimal amount, String failureReason) {
        this.orderId = orderId;
        this.recipientEmail = recipientEmail;
        this.amount = amount;
        this.failureReason = failureReason;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
