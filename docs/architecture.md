# Architecture and Production Readiness

## System shape

The backend is a Java 11 / Spring Boot 2.7 modular monolith. Feature packages own their web, service, repository, DTO, and persistence code; they share common response and exception handling. The normal request path is:

```text
HTTP controller -> application service -> Spring Data repository -> relational database
```

Controllers accept and return DTOs rather than JPA entities. Constructor injection is used throughout. Flyway owns schema changes and Hibernate validates mappings at startup (`ddl-auto: validate`). Open EntityManager in View is disabled.

The React + TypeScript frontend separates customer screens from shared authentication, components, types and API services. A shared Axios client attaches the JWT and unwraps the backend success envelope. The Vite development proxy forwards `/api` to the backend. Protected routes are a UX guard; authorization and ownership remain backend responsibilities. Current-session `401` responses clear the tab-scoped session and redirect to login.

Checkout creates an order before simulating payment. Unconfirmed payment keys and their requested outcomes are stored per user and order in tab-scoped session storage to support replay and reconciliation. This recovery does not survive clearing the tab or switching devices; order creation is not idempotent, and cancellation does not automatically refund payment.

## Runtime configuration

| Profile | Purpose | Database | Swagger / H2 console |
|---|---|---|---|
| `dev` (default) | Local development | File-based H2, MySQL mode | Swagger enabled; H2 console opt-in |
| `test` | Maven tests | Isolated in-memory H2, MySQL mode | Disabled |
| `prod` | Deployment configuration | Required external JDBC settings | Disabled |

`JWT_SECRET` is required in `dev` and `prod`; the test profile contains a test-only signing key. Production must use a randomly generated secret from its secret manager, not a committed value. The production profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `DB_DRIVER_CLASS_NAME`. The repository currently ships only the H2 driver, so a production database driver and connection settings must be added before deployment.

## API contract

Successful JSON responses are wrapped as:

```json
{
  "success": true,
  "timestamp": "2026-03-01T10:00:00Z",
  "data": {}
}
```

Error responses retain the established `timestamp`, `status`, `error`, `message`, and `fieldErrors` fields. `204 No Content` delete responses remain empty. Swagger/OpenAPI is enabled only in the dev profile.

## Security boundaries

- Public registration always assigns `CUSTOMER`; no public flow can create an administrator.
- Public catalog reads and authentication endpoints are unauthenticated.
- Product create/update/delete and user enumeration require `ROLE_ADMIN`.
- A customer may fetch only their own user record and only their own cart, orders, and payments.
- Customers may cancel their own pending or confirmed orders. Admins may advance eligible orders through the permitted progression; cancelled and delivered orders are terminal.
- Security is stateless and uses JWT bearer tokens. CSRF is disabled for this stateless API; frame embedding is restricted to same-origin for the optional local H2 console.
- Authentication/authorization failures return the same JSON error shape as other API errors.
- Notification logs omit email addresses and payment amounts.

Admin provisioning is intentionally an operator-only task and is not exposed as a registration endpoint. Add an auditable admin-management mechanism before operating with real customers.

## Persistence and query behavior

Flyway V6 adds indexes for order history, order-item lookup, and product price filters. V11 adds a `(price, name)` index; product names already have a uniqueness index. B-tree indexes do not generally accelerate case-insensitive contains searches with a leading wildcard, so actual query plans and a suitable full-text strategy need evaluation at scale. Cart queries fetch cart items and products together, and order-history queries fetch order items to avoid the observed per-row lazy-load patterns. Product search is paginated with a maximum page size; `GET /api/products` without recognized search parameters and admin-only `GET /api/users` still return full lists.

The existing V1 migration uses H2 identity syntax, so MySQL mode alone does not make the migration MySQL-compatible. Applied migrations are retained unchanged; a future MySQL migration needs a separately planned baseline and validation of existing data.
Flyway V7 widens product name and description columns and the order-item name snapshot, retaining historical values and existing price constraints.

Flyway V3 already creates the one-cart-per-user and one-line-per-cart/product constraints and requires positive item quantities. Cart mutations check current product stock but do not reserve it; the separate checkout transaction performs the hard stock check. Cart reads create an empty cart in a writable transaction when one does not yet exist.

Flyway V4 creates orders and order items; V7 widens the product-name snapshot. Checkout saves price and name snapshots, deducts stock and clears the cart in one transaction. Order status mutations lock the order row, including when initiated by an administrator, before checking the transition and restoring stock. A cancellation does not automatically refund a payment.

Flyway V8 creates `inventory_movements` and records an opening balance for existing positive stock. Conditional database updates deduct or restore stock atomically, and each successful change writes a movement in the same transaction. Checkout and cancellation process products in ID order to reduce deadlocks. Catalog stock changes lock the product row and record the difference. Product IDs remain in the ledger after product deletion; order-related entries reference the order. The ledger covers changes after V8, not earlier history.

Flyway V9 replaces globally unique payment keys with uniqueness per order and adds a nullable failure reason. Payment operations lock the order before checking replay and transitions. Payment success and order confirmation commit together. Refunds are append-only records referencing the order and copying the successful amount; reporting must account for both the original success and refund. Existing success records with pending orders are not reconciled automatically. V9's MySQL branch has not been verified on MySQL.

Flyway V10 creates `notifications` with type, recipient, subject, body and creation time. Checkout, order-status, payment-success and refund events are handled after business commit; each listener writes its simulated message in a separate transaction. Failures are logged without message contents or recipient and cannot roll back business data. Payment-failure events have no listener. Events are in-process, with no durable outbox or retry, so notifications can be lost after a crash or write failure. Existing events are not backfilled. Records contain recipient addresses and require an appropriate access and retention policy. The V10 MySQL branch has not been verified on MySQL.

## Production limitations and follow-up

- H2 remains the only bundled JDBC driver; the `prod` profile is configuration groundwork, not a turnkey production deployment.
- Configure TLS termination, secrets management, database backups, connection-pool sizing, monitoring/alerts, and a deployment health/readiness strategy in the hosting environment.
- Add rate limiting and account lockout controls before exposing login publicly.
- Admin provisioning and user-list pagination need operational designs before large-scale use.
- Payment integrations remain simulated by design.
