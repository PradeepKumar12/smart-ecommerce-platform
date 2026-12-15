package com.pradeep.ecommerce.payment;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public class RefundRequest {

    @NotBlank(message = "Idempotency key is required")
    @Pattern(
            regexp = "[A-Za-z0-9_-]{1,100}",
            message = "Idempotency key must contain 1-100 letters, numbers, hyphens, or underscores")
    private String idempotencyKey;

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
