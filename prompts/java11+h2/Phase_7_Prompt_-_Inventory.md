# PHASE-7: INVENTORY MODULE

Implement Inventory and Stock Control.

Goals:

- Stock can never go negative.
- Two buyers cannot both buy the last unit (no overselling under concurrent requests).

Implement:

- Stock check during checkout (inside the same transaction as order creation)
- Atomic stock deduction (e.g. `UPDATE product SET stock_quantity = stock_quantity - :qty WHERE id = :id AND stock_quantity >= :qty`, or optimistic/pessimistic locking). Choose one and document why.
- Stock restore when an order is CANCELLED
- Inventory movement history (table: productId, orderId, change, reason, createdAt) for auditing
- Clear 409 error when stock is insufficient, naming the product

Integrate with the existing Order and Cart modules. Do not change existing API contracts.

Add:

- Service Tests
- Concurrency test (multiple threads buying the last units; assert final stock >= 0 and orders match)
- Cancellation restore test
- Rollback test (failure after deduction leaves stock unchanged)

Flyway migration for the movement table.

Update documentation.

Stop after Inventory Module.
