package com.pradeep.ecommerce.payment;

import java.math.BigDecimal;

public class PaymentResponse {

    private final Long id;
    private final Long orderId;
    private final BigDecimal amount;
    private final PaymentStatus status;
    private final String idempotencyKey;
    private final PaymentOperation operation;

    public PaymentResponse(Payment payment) {
        this.id = payment.getId();
        this.orderId = payment.getOrderId();
        this.amount = payment.getAmount();
        this.status = payment.getStatus();
        this.idempotencyKey = payment.getIdempotencyKey();
        this.operation = payment.getOperation();
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public PaymentOperation getOperation() {
        return operation;
    }
}
