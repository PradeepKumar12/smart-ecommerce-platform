package com.pradeep.ecommerce.payment;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;

public class PaymentRequest {

    @NotNull(message = "Order id is required")
    @Positive(message = "Order id must be greater than zero")
    private Long orderId;

    @NotBlank(message = "Idempotency key is required")
    @Pattern(
            regexp = "[A-Za-z0-9_-]{1,100}",
            message = "Idempotency key must contain 1-100 letters, numbers, hyphens, or underscores")
    private String idempotencyKey;

    @NotNull(message = "Simulation mode is required")
    private SimulationMode simulationMode;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public SimulationMode getSimulationMode() {
        return simulationMode;
    }

    public void setSimulationMode(SimulationMode simulationMode) {
        this.simulationMode = simulationMode;
    }
}
