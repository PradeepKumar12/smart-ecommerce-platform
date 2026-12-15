package com.pradeep.ecommerce.product;

public class InvalidProductSearchException extends RuntimeException {

    public InvalidProductSearchException(String message) {
        super(message);
    }
}
