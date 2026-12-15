package com.pradeep.ecommerce.payment;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

public class PaymentActionRequest {

    @Pattern(
            regexp = IdempotencyKey.PATTERN,
            message = IdempotencyKey.INVALID_MESSAGE)
    private String idempotencyKey;

    @NotNull(message = "Simulation mode is required")
    private SimulationMode simulationMode;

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
