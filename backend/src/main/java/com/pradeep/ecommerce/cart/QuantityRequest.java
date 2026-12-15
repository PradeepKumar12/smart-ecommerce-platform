package com.pradeep.ecommerce.cart;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class QuantityRequest {

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be greater than zero")
    private Integer quantity;

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
