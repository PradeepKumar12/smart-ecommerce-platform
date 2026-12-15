package com.pradeep.ecommerce.exception;

public class InventoryCapacityException extends RuntimeException {

    public InventoryCapacityException(String productName) {
        super("Stock capacity exceeded for " + productName);
    }
}
