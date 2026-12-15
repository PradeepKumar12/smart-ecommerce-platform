# PHASE-12: SELLER BACKEND AND OWNERSHIP

Implement the Seller backend.

Seller Account:

- POST /api/seller/register (creates a user with ROLE_SELLER and a SellerProfile: storeName, status ACTIVE or SUSPENDED)
- GET/PUT /api/seller/profile
- A SUSPENDED seller cannot create or edit products.

Flyway migrations:

- products.seller_id (nullable; existing products stay platform-owned with NULL)
- order_items.seller_id (backfilled from products where possible)
- seller_profiles table
- Indexes on seller_id

Seller APIs (ROLE_SELLER only, always scoped to the logged-in seller):

- Product CRUD for own products
- Inventory: update stock for own products, low-stock list (threshold configurable)
- Orders containing own items (seller sees only their own order items, not other sellers' items in the same order)
- Seller Sales Data: total orders, sold quantity, daily sales, monthly sales
- Seller Earnings: gross sales, refunds, net revenue

Financial rules:

- Calculate from persisted order items and verified payment records.
- BigDecimal only.
- Do not count CANCELLED orders or unpaid orders as sales.
- Refunded payments reduce net revenue exactly once.
- Duplicate payment events must not inflate sales.
- Handle partial cancellations.

Ownership rules:

- A seller must never read or modify another seller's products, inventory, orders or earnings. Return 404 (not 403) for other sellers' resources so IDs are not leaked.
- Update the Phase 4 product security: ADMIN may manage all products, SELLER only own products.

Add:

- Unit tests and integration tests
- Ownership tests (seller A vs seller B on every endpoint)
- Financial tests (refund, cancellation, partial cancellation, duplicate payment event)
- SQL practice queries for sales reports

Update documentation.

Stop after Seller Backend.
