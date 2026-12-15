# PHASE-6: ORDER MODULE

Implement Order Management.

Create:

- Order
- OrderItem

OrderItem must snapshot at purchase time: productId, productName, unitPrice (BigDecimal), quantity, lineTotal. Later price changes must not affect old orders.
(sellerId is added to OrderItem in Phase 12 through a Flyway migration.)

Features:

- Checkout (cart to order, then clear cart)
- Order History (own orders only, newest first)
- Order Details (own order only)
- Cancel Order (only while PENDING or CONFIRMED)

Status:

- PENDING
- CONFIRMED
- SHIPPED
- DELIVERED
- CANCELLED

Allowed transitions only: PENDING to CONFIRMED to SHIPPED to DELIVERED, and PENDING/CONFIRMED to CANCELLED. Reject everything else with 409.

Use:

- @Transactional (checkout must be all-or-nothing)

Rules:

- Empty cart cannot be checked out.
- Order total is computed on the server from current product prices.
- Another user's order returns 404.

Add:

- Service Tests
- Integration Tests (checkout rollback on failure, status transitions, ownership)
- SQL practice queries in database/practice-queries/

Update documentation.

Stop after Order Module.
