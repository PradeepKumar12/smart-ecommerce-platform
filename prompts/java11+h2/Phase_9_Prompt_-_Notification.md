# PHASE-9: NOTIFICATION MODULE

Implement Notification Module.

Simulate (no real email, no SMTP):

- Order Confirmation Email
- Payment Success Email
- Order Status Updates
- Refund Notification

Create:

- NotificationService
- Notification entity/table (type, recipient, subject, body, createdAt) so later tests can verify what was sent
- Application events: OrderPlaced, OrderStatusChanged, PaymentSucceeded, PaymentRefunded

Use:

- Event Driven Design
- Spring Application Events with `@TransactionalEventListener(phase = AFTER_COMMIT)` so no notification is sent for a rolled-back transaction
- Async handling is optional. If used, configure the executor explicitly.

Rules:

- A notification failure must never fail or roll back the order or payment.
- Never put passwords or tokens in a notification body.
- Order and Payment modules publish events only. They do not call NotificationService directly.

Add Tests:

- Event published means notification stored
- Rolled-back transaction means no notification
- Listener failure does not affect the business operation

Flyway migration.

Update documentation.

Stop after Notification Module.
