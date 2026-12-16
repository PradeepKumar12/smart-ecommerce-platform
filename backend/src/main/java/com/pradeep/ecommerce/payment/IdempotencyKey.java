package com.pradeep.ecommerce.payment;

public final class IdempotencyKey {

    public static final String PATTERN = "[A-Za-z0-9_-]{1,100}";
    public static final String INVALID_MESSAGE =
            "Idempotency key must contain 1-100 letters, numbers, hyphens, or underscores";

    private IdempotencyKey() {
    }

    public static String resolve(String header, String body) {
        if (header != null && body != null && !header.equals(body)) {
            throw new InvalidIdempotencyKeyException("Header and body idempotency keys must match");
        }
        String key = header != null ? header : body;
        if (key == null || !key.matches(PATTERN)) {
            throw new InvalidIdempotencyKeyException(INVALID_MESSAGE);
        }
        return key;
    }
}
