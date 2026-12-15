# Final Repository Review

## Scope and verification

Reviewed the backend architecture, authentication and authorization, service and persistence flows, Flyway migrations, frontend API/auth flows, tests, and project documentation. This review is against commit `6b4f9ea` on `main`.

Verification on the reviewed checkout:

- `cd backend; mvn test` — **62 tests passed**, 0 failures, 0 errors, 0 skipped.
- `cd frontend; npm.cmd test` — **3 tests passed**.
- `cd frontend; npm.cmd run build` — passed.
- `cd frontend; npm.cmd run lint` — passed.

The application code was not modified for this review. The changes in this commit are limited to this report.

## Summary

The repository has a clear layered modular-monolith structure, uses DTOs rather than exposing entities, keeps schema management in Flyway, and applies ownership checks to customer data. Product writes and user enumeration are role-restricted; public registration creates customers only. Inventory deduction uses transactional service boundaries and row locking, and payment requests have idempotency keys.

The most important follow-ups are to reconcile payment and order states before connecting a real payment provider, and to treat the current `prod` profile as configuration groundwork rather than a deployable production database setup. Test coverage exercises many unit and MVC cases but does not yet verify the transactional and concurrent order/payment workflows end to end.

## Findings

### High priority — resolve before real payment processing

1. **Payment and order lifecycles can diverge.** A successful payment is recorded and emits an event, but does not advance the order from `PENDING`. Customers may cancel pending orders, which restores inventory without refunding the successful payment. Conversely, refunding records `REFUNDED` without changing the order state. Payment initiation also does not reject orders based on their lifecycle status. These paths can create inconsistent payment, order, and inventory states. Payment remains simulated today, so this is a readiness blocker before integrating a real provider rather than evidence of a current external charge. See [PaymentService.java](../backend/src/main/java/com/pradeep/ecommerce/payment/PaymentService.java#L41) and [OrderService.java](../backend/src/main/java/com/pradeep/ecommerce/order/OrderService.java#L103).

   **Recommendation:** Define allowed payment/order transitions together. Confirm an order on payment success, define cancellation/refund behavior for paid orders, reject payment for ineligible states, and cover rollback/retry/concurrency behavior with integration tests.

2. **The production profile has no production database driver.** The `prod` profile requires an external JDBC driver setting, but the only database driver in the Maven dependencies is H2. As configured, it cannot connect to a target such as MySQL until that driver and its migration compatibility are supplied. The limitation is documented, but it blocks a real deployment. See [application-prod.yml](../backend/src/main/resources/application-prod.yml#L1), [pom.xml](../backend/pom.xml#L71), and [architecture.md](architecture.md#L56).

   **Recommendation:** Add and validate the chosen production driver and Flyway migrations against that database before treating the profile as deployable.

### Medium priority

3. **The catch-all exception handler can return the wrong HTTP status.** `@ExceptionHandler(Exception.class)` maps every otherwise-unhandled MVC exception to 500. That can misreport framework errors such as unsupported methods or media types (normally 405/415); database uniqueness and foreign-key violations also fall through to a generic 500 rather than a meaningful conflict response. See [GlobalExceptionHandler.java](../backend/src/main/java/com/pradeep/ecommerce/exception/GlobalExceptionHandler.java#L192).

   **Recommendation:** Preserve Spring's standard MVC status mappings, add explicit handlers for expected request and persistence conflicts, and reserve the generic 500 response for genuinely unexpected failures.

4. **Order status events use the acting user's email as the recipient.** When an administrator updates another user's order, the event is populated with the administrator's email. The current notification implementation only logs metadata, so this is a latent recipient bug for a future email or messaging adapter. See [OrderService.java](../backend/src/main/java/com/pradeep/ecommerce/order/OrderService.java#L111).

   **Recommendation:** Populate the event from the order owner and test the administrator-updates-another-user's-order case.

5. **The health endpoint is not a readiness check.** It always returns `UP` without checking the database or other required dependencies. A hosting platform could therefore continue routing traffic while the application cannot serve requests. See [HealthController.java](../backend/src/main/java/com/pradeep/ecommerce/common/HealthController.java#L15).

   **Recommendation:** Separate liveness from readiness and have readiness report dependency health, while avoiding exposure of sensitive diagnostics.

6. **Critical workflows lack persistence and concurrency integration coverage.** The 62 backend tests include service tests and MVC slices; the only `@DataJpaTest` covers product search. Payment and order service tests use mocks, so they do not prove transaction rollback, database constraints, row-lock behavior, idempotency races, or the payment/cancellation interaction. The frontend has three tests across the API-envelope helper and product search page, with no automated auth, cart, checkout, or order-history flow tests. See [ProductRepositoryTest.java](../backend/src/test/java/com/pradeep/ecommerce/product/ProductRepositoryTest.java#L17), [PaymentServiceTest.java](../backend/src/test/java/com/pradeep/ecommerce/payment/PaymentServiceTest.java#L63), and the frontend [test files](../frontend/src).

   **Recommendation:** Add focused integration tests for checkout rollback and concurrent inventory deduction, payment retry/refund/idempotency and order transitions, ownership enforcement with real JWTs, plus frontend auth/cart/checkout smoke flows.

7. **Some list/query paths will not scale with data growth.** `GET /api/products` and admin `GET /api/users` load complete tables, while product search is paginated. The latest-payment query orders by payment ID for an order, but Flyway has no composite index for `(order_id, id)`. These are documented or low-risk at current scale, but can cause increasing latency and memory use. See [ProductService.java](../backend/src/main/java/com/pradeep/ecommerce/product/ProductService.java#L39), [UserController.java](../backend/src/main/java/com/pradeep/ecommerce/user/UserController.java#L42), [PaymentRepository.java](../backend/src/main/java/com/pradeep/ecommerce/payment/PaymentRepository.java#L13), and [V6__add_query_indexes.sql](../backend/src/main/resources/db/migration/V6__add_query_indexes.sql).

   **Recommendation:** Add bounded pagination to both list APIs and confirm the payment index with query plans on the selected production database.

8. **Browser tokens are readable by JavaScript.** The frontend stores the bearer token in `sessionStorage`. This is tab-scoped and the UI clears it on a 401, but any future cross-site scripting flaw could expose the token. No XSS path was confirmed in the reviewed React rendering. See [AuthProvider.tsx](../frontend/src/auth/AuthProvider.tsx#L12) and [client.ts](../frontend/src/api/client.ts#L11).

   **Recommendation:** For a same-site production deployment, evaluate an `HttpOnly`, `Secure`, `SameSite` cookie design with appropriate CSRF protection. If bearer storage is retained, use a short token lifetime and a restrictive Content Security Policy.

### Lower priority

9. **Email normalization depends on the host's default locale.** Registration and login call `toLowerCase()` without a locale. Locale-sensitive casing can produce inconsistent normalized addresses between environments. See [UserService.java](../backend/src/main/java/com/pradeep/ecommerce/user/UserService.java#L29) and [AuthService.java](../backend/src/main/java/com/pradeep/ecommerce/auth/AuthService.java#L35).

   **Recommendation:** Normalize case using `Locale.ROOT` and apply the same normalization consistently.

10. **Cart quantity merging has no upper bound or overflow guard.** Adding two valid integer quantities uses unchecked integer addition. Large quantities can overflow and then fail at persistence constraints, producing an unexpected server error. See [CartService.java](../backend/src/main/java/com/pradeep/ecommerce/cart/CartService.java#L47) and [V3__create_carts.sql](../backend/src/main/resources/db/migration/V3__create_carts.sql).

   **Recommendation:** Define a maximum cart quantity, reject overflow before mutation, and return a clear validation/conflict response.

11. **The README still labels the project as being in “Phase 1 Status.”** The document describes later modules elsewhere, so this heading is stale and makes the project status unclear. See [README.md](../README.md#L17).

   **Recommendation:** Replace the phase-specific heading with a current project overview or feature summary.

## Additional improvement suggestions

- Add database check constraints for non-negative order totals, payment amounts, and order-item prices/subtotals, matching the existing product price/stock constraints in [V1__create_products.sql](../backend/src/main/resources/db/migration/V1__create_products.sql).
- Use UTC-based instants for persisted timestamps and inject a `Clock` where time-dependent business behavior needs deterministic tests.
- Add login rate limiting and account-abuse controls before public exposure; these are already listed as production follow-ups in [architecture.md](architecture.md#L56).
- Treat duplicate checks as advisory and translate database unique-constraint races into stable 409 responses.
- Use an outbox or equivalent durable event publication strategy if order/payment notifications become operationally important.

## Refactoring suggestions

1. Centralize order lifecycle rules in a small policy/domain service used by both order and payment operations, so allowed transitions and compensation rules cannot drift.
2. Keep the existing feature-package boundaries, but add focused persistence integration tests around service transactions rather than broadening controller responsibilities.
3. Separate API exception mapping into expected client/domain/database failures versus unexpected server failures; retain consistent error payloads without flattening framework status codes.
4. If payment integration is added, put provider calls behind a payment-gateway interface and coordinate external calls with durable idempotency and event/outbox handling rather than coupling provider behavior directly to controllers.

## Security observations

- **Strengths:** public registration always assigns `CUSTOMER`; product mutation and user enumeration require `ADMIN`; user, cart, order, and payment access is owner-scoped; the API is stateless and uses signed bearer tokens; notification logs omit email and amount.
- **Before deployment:** supply the production database driver, TLS and secret management, dependency monitoring, login rate limiting/abuse controls, operational admin provisioning, and a real readiness strategy. The existing docs already identify most of these as deployment follow-ups.
- No confirmed authorization bypass was found in the reviewed routes. The token-storage note above is a hardening recommendation, not a finding of an existing XSS vulnerability.

## Interview questions

1. How do ownership-scoped repository queries help prevent insecure direct object reference (IDOR) bugs?
2. Why does checkout need transaction boundaries and pessimistic stock locking, and how would you test simultaneous purchases of the last unit?
3. How should payment success, order confirmation, cancellation, and refund transitions be coordinated so that inventory and payment states remain consistent?
4. Why use Flyway with Hibernate schema validation instead of relying on `ddl-auto=update`?
5. What index would support retrieving the latest payment for an order, and how would you verify that it improves the actual query plan?
6. What are the security and operational trade-offs between storing a JWT in `sessionStorage` and using an `HttpOnly` cookie?
