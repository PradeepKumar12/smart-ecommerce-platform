package com.pradeep.ecommerce.payment;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;

public class PaymentRequest {

    @NotNull(message = "Order id is required")
    @Positive(message = "Order id must be greater than zero")
    private Long orderId;

    @Pattern(
            regexp = IdempotencyKey.PATTERN,
            message = IdempotencyKey.INVALID_MESSAGE)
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
