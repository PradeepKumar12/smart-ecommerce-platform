package com.pradeep.ecommerce.common;

import java.time.Instant;

public class ApiResponse<T> {

    private final boolean success;
    private final Instant timestamp;
    private final T data;

    private ApiResponse(T data) {
        this.success = true;
        this.timestamp = Instant.now();
        this.data = data;
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(data);
    }

    public boolean isSuccess() {
        return success;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public T getData() {
        return data;
    }
}
