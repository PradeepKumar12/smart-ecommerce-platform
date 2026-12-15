package com.pradeep.ecommerce.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String productName, int available, int requested) {
        this(productName, available, (long) requested);
    }

    public InsufficientStockException(String productName, int available, long requested) {
        super("Insufficient stock for " + productName
                + ": available=" + available + ", requested=" + requested);
    }
}
