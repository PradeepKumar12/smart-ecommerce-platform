# PHASE-16: FULL INTEGRATION TESTING

Write end-to-end backend integration tests (Spring Boot Test + H2). Do not change production code except to fix real bugs found. Report each bug.

Scenarios:

- Customer registration, login, add to cart, checkout, payment success
- Seller creates product, customer buys it, seller sees the sale and earnings
- Inventory deducted on order and restored on cancellation
- Order status flow to DELIVERED
- Payment failure, retry, duplicate Idempotency-Key, refund
- Notifications stored for each step
- Customer order history shows only own orders
- Seller sales report matches order and payment records (including refund)
- Admin sees platform data
- Role-based access matrix (customer, seller, admin, anonymous across all endpoint groups)

Negative and edge cases:

- Insufficient stock, empty cart, invalid transitions, expired token, seller touching another seller's data, concurrent purchase of the last unit

Optional: a small frontend smoke test using the existing test setup. Do not add paid tools.

Report test counts and any bugs found.

Update documentation.

Stop after Integration Testing.
