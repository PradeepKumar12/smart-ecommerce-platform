package com.pradeep.ecommerce.exception;

public class AdminCannotDisableSelfException extends RuntimeException {
    public AdminCannotDisableSelfException() {
        super("An administrator cannot disable their own account");
    }
}
