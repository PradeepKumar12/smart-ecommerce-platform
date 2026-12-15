# PHASE-8: PAYMENT MODULE

Implement Simulated Payment Module.

Create: Payment

Fields: id, orderId, amount (BigDecimal, taken from the order, never from the client), status, idempotencyKey, failureReason, createdAt, updatedAt

States:

- PENDING
- SUCCESS
- FAILED
- REFUNDED

Allowed transitions: PENDING to SUCCESS or FAILED, FAILED to PENDING (retry), SUCCESS to REFUNDED. Nothing else.

Features:

- Initiate Payment (own order only, order must be PENDING)
- Retry Failed Payment
- Refund Payment (only SUCCESS payments; ADMIN only)

Rules:

- No Real Payment Gateway.
- Simulation must be deterministic and testable (for example a configurable rule or a special test amount or header), not random.
- Successful payment moves the order from PENDING to CONFIRMED.
- Refund marks the payment REFUNDED. Refunded amounts must be traceable for seller earnings in Phase 12.
- One SUCCESS payment per order.

Add:

- Duplicate Request Protection: `Idempotency-Key` header, unique constraint on (orderId, idempotencyKey). Repeating the same key returns the original result and never creates a second payment.
- Publish payment events (PaymentSucceeded, PaymentFailed, PaymentRefunded) for Phase 9.
- Payment Tests (happy, failed, retry, refund, duplicate key, wrong owner, invalid transition)
- SQL practice queries

Flyway migration.

Update documentation.

Stop after Payment Module.
