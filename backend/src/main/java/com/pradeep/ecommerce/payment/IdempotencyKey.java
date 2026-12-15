package com.pradeep.ecommerce.payment;

final class IdempotencyKey {

    static final String PATTERN = "[A-Za-z0-9_-]{1,100}";
    static final String INVALID_MESSAGE =
            "Idempotency key must contain 1-100 letters, numbers, hyphens, or underscores";

    private IdempotencyKey() {
    }

    static String resolve(String header, String body) {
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
