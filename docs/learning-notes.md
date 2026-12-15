# Production Readiness Learning Notes

- A response contract change should be made at a clear boundary. Controllers explicitly declare `ApiResponse<T>`, which keeps OpenAPI response schemas aligned with runtime JSON.
- Spring Security filter-chain failures happen before MVC advice, so authentication and access-denied handlers must serialize the API's error model independently.
- Environment placeholders without fallback secrets make misconfiguration visible at startup. Test credentials belong only in the test profile.
- Access checks must constrain the query as well as the route: non-admin user lookup combines the requested ID with the authenticated email; admins may read any user, while order/cart/payment operations are owner-scoped.
- JWT expiration can be configured in milliseconds, with the older minute setting retained as a fallback. A signed role must still match the user's current persisted role.
- Fetch graphs and targeted indexes solve different performance problems: fetch graphs reduce repeated relationship reads; indexes reduce database work for matching/filtering.
- API DTO validation should reflect storage precision and domain constraints, such as positive identifiers and two-decimal currency values.
- H2 file mode persists local data across restarts; MySQL compatibility mode is useful for testing but does not prove that H2-specific Flyway migrations run on MySQL.
- Expanding a product name also requires expanding the purchase-time name snapshot so that checkout can persist every valid product.
- Password complexity is validated at registration; enforcing a new registration policy during login would lock out existing users.
- A database uniqueness constraint resolves concurrent registration races; duplicate-key errors are checked after rollback and translated to a conflict only when the email exists.
- Cart stock checks are advisory: stock can change before checkout, so only checkout's transactional inventory check can prevent overselling. Merge quantities must be added without integer overflow before comparing against stock.
- Persisting product names and prices on order items preserves purchase-time history when catalog details later change.
- A transaction rolls back earlier inventory deductions when checkout fails; locking the order before a status transition prevents concurrent cancellations from restoring stock twice.
- A conditional SQL update checks and changes stock in one operation, avoiding stale ORM entity state during concurrent checkout. The inventory ledger and stock change commit or roll back together.
- Scope idempotency keys to the resource and lock that resource before checking a replay or creating a payment; retain the original result when later operations occur.
- Append-only refund records preserve the successful attempt for audit, but financial reports must subtract refunds to avoid overstating revenue.
- Transactional event listeners can defer notifications until commit, but in-process events are not durable across process failures.
