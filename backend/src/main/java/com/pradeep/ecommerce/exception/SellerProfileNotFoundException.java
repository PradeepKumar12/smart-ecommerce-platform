package com.pradeep.ecommerce.exception;

public class SellerProfileNotFoundException extends RuntimeException {
    public SellerProfileNotFoundException(Long userId) {
        super("Seller profile not found for user " + userId);
    }
}
