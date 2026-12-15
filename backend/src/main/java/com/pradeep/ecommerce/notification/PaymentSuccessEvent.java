package com.pradeep.ecommerce.notification;

import java.math.BigDecimal;

public class PaymentSuccessEvent {

    private final Long orderId;
    private final String recipientEmail;
    private final BigDecimal amount;

    public PaymentSuccessEvent(Long orderId, String recipientEmail, BigDecimal amount) {
        this.orderId = orderId;
        this.recipientEmail = recipientEmail;
        this.amount = amount;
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
}
