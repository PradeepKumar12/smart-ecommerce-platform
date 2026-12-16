package com.pradeep.ecommerce.exception;

public class SellerSuspendedException extends RuntimeException {
    public SellerSuspendedException() {
        super("Suspended sellers cannot create or modify products");
    }
}
