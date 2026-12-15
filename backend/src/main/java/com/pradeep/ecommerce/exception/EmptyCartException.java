package com.pradeep.ecommerce.exception;

public class EmptyCartException extends RuntimeException {

    public EmptyCartException() {
        super("Cannot checkout because the cart is empty");
    }
}
