package com.pradeep.ecommerce.payment;

import javax.validation.constraints.Pattern;

public class RefundRequest {

    @Pattern(
            regexp = IdempotencyKey.PATTERN,
            message = IdempotencyKey.INVALID_MESSAGE)
    private String idempotencyKey;

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
