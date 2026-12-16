# Smart E-Commerce Platform

A modular-monolith e-commerce order management platform built incrementally.

## Technology Stack

- Java 11
- Spring Boot 2.7.18
- Maven
- H2 file database in MySQL compatibility mode
- Flyway
- Spring Data JPA
- Springdoc OpenAPI / Swagger UI
- JUnit 5
- Mockito

## Phase 1 Status

The bootstrap phase provides:

- Spring Boot application startup
- H2 database configuration
- Flyway migration setup
- A health check API
- A smoke test

## Run the Backend

```powershell
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-characters"
cd backend
mvn spring-boot:run
```

The default `dev` profile starts the application at `http://localhost:8080` using a persistent H2 database at `backend/data/ecommerce` when launched from `backend/`. Data now persists across restarts; any data from the earlier in-memory default is not migrated. `DB_URL` overrides this default, including its compatibility mode. `JWT_SECRET` is required; do not use the example value outside local development. The H2 console is disabled by default; opt in for local development with `$env:H2_CONSOLE_ENABLED = "true"`.

Flyway retains its existing migrations and checksums. The existing V1 uses H2 identity syntax and is not directly executable on MySQL; H2's MySQL mode does not make that migration MySQL-compatible.

## Health Check

```text
GET /api/health
```

Example response:

```json
{
  "success": true,
  "timestamp": "2026-03-01T10:00:00Z",
  "data": {
    "status": "UP"
  }
}
```

Swagger UI and the OpenAPI document are available in the dev profile at `/swagger-ui.html` and `/v3/api-docs`.

## Product APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/products` | Create a product |
| GET | `/api/products` | List all products; recognized search parameters select paginated search |
| GET | `/api/products/{id}` | Get a product |
| PUT | `/api/products/{id}` | Update a product |
| DELETE | `/api/products/{id}` | Delete a product |
| GET | `/api/products/search` | Search products with filters, pagination, and sorting |

Search is available on `/api/products` when any recognized search parameter is present, and on `/api/products/search` with or without parameters. The no-parameter `/api/products` response remains the legacy unpaginated array. Search supports optional `name` (case-insensitive literal substring), `minPrice`, and `maxPrice` filters. Pagination is zero-based and defaults to `page=0&size=10`; page size is limited to 100. Use `sort=field,direction`, where the field is `name`, `price`, or `createdAt` and direction is `asc` or `desc`. The existing `sortBy` and `sortDirection` parameters remain supported, but cannot be combined with `sort`. Ties are ordered by product ID.

Example:

```text
GET /api/products?name=laptop&minPrice=500&maxPrice=1500&page=0&size=10&sort=price,asc
```

The successful search response envelope contains `data.content` and pagination metadata (`data.page`, `data.size`, `data.totalElements`, `data.totalPages`, `data.first`, and `data.last`). Unknown parameters alone leave the legacy list behavior unchanged. Flyway V11 adds a `(price, name)` index alongside the existing price and unique-name indexes; a leading-wildcard substring search cannot generally use a B-tree for direct name lookup.

Create example:

```json
{
  "name": "Laptop",
  "description": "Office laptop",
  "price": 999.99,
  "stockQuantity": 10
}
```

Validation rules:

- Name: required, 2 to 150 characters after trimming
- Description: maximum 1000 characters
- Price: required, greater than zero, with at most two decimal places
- Stock quantity: required, zero or greater
- Product names must be unique

These rules apply to new products and updates. Existing zero-price or one-character-name products remain readable, but must meet the new rules when updated.

## User APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users/register` | Register a customer |
| GET | `/api/users/{id}` | Get own record, or any user as ADMIN |
| GET | `/api/users` | List users (ADMIN only) |

Registration example:

```json
{
  "firstName": "Pradeep",
  "lastName": "Kumar",
  "email": "pradeep@example.com",
  "password": "Password123!"
}
```

New passwords must be 8-72 characters and contain an uppercase letter, a lowercase letter, a digit, and a symbol. Passwords are hashed with BCrypt. Registration responses never contain password hashes. Existing accounts can continue using their current passwords.
Email addresses are normalized to lowercase and must be unique. New users receive the `CUSTOMER` role.

## Authentication APIs

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated current user |
| POST | `/api/products` | ADMIN bearer token required |
| PUT | `/api/products/{id}` | ADMIN bearer token required |
| DELETE | `/api/products/{id}` | ADMIN bearer token required |
| GET | `/api/products/**` | Public |

Login example:

```json
{
  "email": "pradeep@example.com",
  "password": "Password123!"
}
```

Send the returned token in protected requests:

```text
Authorization: Bearer <token>
```

Tokens expire after 60 minutes by default. Set `JWT_SECRET` to a random secret of at least 32 UTF-8 bytes and optionally set `JWT_EXPIRATION_MS` to a positive lifetime in milliseconds. The legacy `JWT_EXPIRATION_MINUTES` setting remains supported when `JWT_EXPIRATION_MS` is unset. Registration always creates a `CUSTOMER`; `SELLER` and `ADMIN` roles cannot be selected through registration.
Public registration always creates a `CUSTOMER`; an administrator must be provisioned through a trusted operator-only process. There is intentionally no public admin-registration path.

## Cart APIs

All cart endpoints require a valid Bearer token.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/cart` | View the authenticated user's cart |
| POST | `/api/cart/items` | Add or merge a product in the cart |
| PUT | `/api/cart/items/{productId}` | Update an item's quantity |
| DELETE | `/api/cart/items/{productId}` | Remove a product from the cart |

Add item example:

```json
{
  "productId": 1,
  "quantity": 2
}
```

Update quantity example:

```json
{
  "quantity": 3
}
```

Cart ownership is derived only from the authenticated user; the item routes use product IDs and operate only on that user's cart. A missing owned item returns `404`. Quantities must be positive and cannot exceed current stock, including when a repeated add merges into an existing line; insufficient stock returns `409`. This is a soft check, not a reservation: checkout validates and deducts stock separately. Cart responses include each line's `subtotal` and the cart `total`.

## Order APIs

All order endpoints require a valid Bearer token.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders/checkout` | Convert the authenticated user's cart into an order |
| GET | `/api/orders` | Get the authenticated user's order history |
| GET | `/api/orders/{id}` | Get an owned order |
| PUT | `/api/orders/{id}/status` | Update an owned order status |

Status values:

- `PENDING`
- `CONFIRMED`
- `SHIPPED`
- `DELIVERED`
- `CANCELLED`

Customers can cancel their own pending or confirmed orders; administrators may advance or cancel eligible orders. The only other transitions are `PENDING` -> `CONFIRMED` -> `SHIPPED` -> `DELIVERED`. Repeated or invalid transitions return `409`; cancelled and delivered orders are terminal. Customer cancellation example:

```json
{
  "status": "CANCELLED"
}
```

Checkout is transactional. It snapshots product IDs, names, current prices, quantities and subtotals into order items, clears the cart, and leaves the order in `PENDING` status. A failed checkout rolls back stock deductions and preserves the cart. Orders and history are scoped to the authenticated user; an unowned order returns `404`. Cancellation restores stock but does not automatically refund a simulated payment.

## Inventory Rules

- Checkout uses a conditional atomic database update to deduct stock within the order transaction.
- Insufficient stock returns HTTP 409 and rolls back checkout.
- Stock can never become negative.
- Cancelling an order restores each cancelled order item's quantity exactly once.
- Flyway V8 creates an inventory movement ledger. Checkout, cancellation, product stock changes, and product removal are recorded transactionally; existing stock is captured as an opening balance. Historical movements before V8 cannot be reconstructed.

## Payment APIs

Payment endpoints require a valid Bearer token. Initiation, retry, and reads are restricted to the order owner; refunds require an administrator. All results are deterministic simulations; no external payment gateway is contacted.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/payments` | Initiate a simulated payment |
| POST | `/api/payments/{orderId}/retry` | Retry the latest failed payment |
| POST | `/api/payments/{orderId}/refund` | ADMIN: refund the latest successful payment |
| GET | `/api/payments/{orderId}` | Get latest payment result |

Initiate example with header `Idempotency-Key: order-1-attempt-1`:

```json
{
  "orderId": 1,
  "simulationMode": "SUCCESS"
}
```

Set `simulationMode` to `FAILED` to simulate a decline. The amount is always taken from the order. A successful initiation or retry confirms a pending order in the same transaction. Retry requires a failed latest attempt; an admin refund requires a successful latest attempt. Refund accepts the header without a request body. The legacy `idempotencyKey` body field is also accepted; if both are provided, they must match. Keys contain 1-100 letters, numbers, hyphens or underscores. Repeating a key for the same order and operation returns the original result, even if the order has since changed; using it for another operation on that order returns `409`. The same key may be used for a different order.

Flyway V9 scopes key uniqueness to the order and adds failure reasons. Payment attempts are append-only: a refund creates a `REFUNDED` record with the original amount, while the original `SUCCESS` record remains for replay and audit. Financial reports must subtract refunds rather than summing all successful rows as net revenue. Cancellation does not automatically refund, and refund does not change order or inventory status. Existing successful payments with pending orders are not automatically reconciled by the migration. MySQL migration compatibility has not been verified.

## Notifications

Order checkout, payment success, payment failure, payment refund, and order status changes publish Spring application events. After commit, order confirmation, payment success, order status and refund listeners record simulated emails in the `notifications` table created by Flyway V10. Each record contains its type, recipient, subject, body and creation time; there is no notification API and no SMTP or external provider. Payment-failure events currently have no notification handler.

Notification writes run in a separate transaction. A failure is logged without recipient or message contents and does not undo the order or payment. These in-process events are not durable: a process crash after business commit or a notification write failure can lose a notification; there is no automatic retry. Notification records contain recipient addresses and should be protected and retained according to the deployment's data policy. Existing events are not backfilled.

## Seller Backend

Phase 12 adds public seller registration and seller-only profile, product, inventory, order, sales and earnings APIs. Seller registration is role-forcing: `ROLE_SELLER` is assigned by the server and a seller profile is created with `ACTIVE` status.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/seller/register` | Public seller registration |
| GET/PUT | `/api/seller/profile` | Read or update the seller profile |
| GET/POST | `/api/seller/products` | List or create owned products |
| GET/PUT/DELETE | `/api/seller/products/{productId}` | Read, update or delete an owned product |
| PUT | `/api/seller/inventory/{productId}` | Update stock for an owned product |
| GET | `/api/seller/inventory/low-stock?threshold=10` | List owned low-stock products |
| GET | `/api/seller/orders` | List orders containing owned items |
| GET | `/api/seller/orders/{orderId}` | Read only the owned seller items in an order |
| GET | `/api/seller/sales` | Sold quantity, order count and gross sales by day/month |
| GET | `/api/seller/earnings` | Gross sales, refunds and net revenue |

Seller routes require `ROLE_SELLER`. Other sellers' resources return `404`. Suspended sellers may maintain profile data but cannot create or edit products or inventory. Existing products remain platform-owned when `seller_id` is `NULL`; Flyway V12 adds `seller_id` and seller-profile tables plus indexes.

## React Frontend

The React + TypeScript frontend lives in `frontend/`. Start the Spring backend on port `8080`, then run:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Vite serves the app at `http://localhost:5173` and proxies `/api` requests to the backend. The frontend provides product search and details, registration and login, cart management, simulated payment, order history and cancellation, and a basic profile. JWTs are kept in tab-scoped session storage. Payments are simulations only; cancellation does not automatically refund a payment. See [frontend/README.md](frontend/README.md) for configuration, checkout recovery and test commands.

The Phase 13 seller dashboard is available at `/seller/login` and `/seller/register`. Authenticated sellers can open the overview, owned products, inventory, own-order items, sales and earnings pages. Customer and administrator browser sessions are redirected away from the seller area; backend seller authorization remains the authority.

The Phase 15 admin dashboard is available at `/admin/login`. An operator-provisioned `ADMIN` can manage customers, seller accounts and catalog listings; monitor inventory, orders and payments; issue confirmed simulated refunds; and review platform revenue reports. Lists use backend pagination and supported server-side filters. The browser role guard improves navigation only; the backend continues to enforce admin authorization.

Customer, seller, and admin pages are lazy-loaded by route. Sales reports use grouped database projections to avoid per-order payment and refund queries. See [docs/performance-report.md](docs/performance-report.md) for before/after query counts, bundle measurements, limitations, and the repeatable local HTTP check. When the backend is already running locally, run `.\scripts\performance-check.ps1 -Requests 100` from the repository root.

## Admin Backend

All `/api/admin/**` APIs require `ROLE_ADMIN`. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` before startup to provision the first administrator; public registration never creates admins and the startup runner skips when an admin already exists.

Admin APIs provide paginated customer, seller, product, order, inventory and payment management; order/payment filters use status and ISO dates; seller suspension and customer disabling invalidate normal login. Product disablement removes a product from public catalog/cart/checkout access while preserving historical records. Mutating admin operations write an audit row containing actor, action, target type and target ID.

## Test

```powershell
cd backend
mvn clean verify

cd ..\frontend
npm.cmd test
npm.cmd run test:coverage
npm.cmd run build
npm.cmd run lint
```

The Phase 17 static-analysis, test-coverage and dependency-review results are in [docs/code-quality-report.md](docs/code-quality-report.md). JaCoCo reports are generated under `backend/target/site/jacoco/`; Vitest coverage output is under the ignored `frontend/coverage/` directory.

Phase 18 security controls and remaining risks are documented in [docs/security-review.md](docs/security-review.md). The `dev` profile allows the local Vite origin `http://localhost:5173` by default; override it with `CORS_ALLOWED_ORIGINS` as a comma-separated exact-origin allowlist. Production deployments must configure their own origins. Bearer-token CORS does not enable credentials.

Phase 21 production-readiness findings, per-check status, and outstanding blockers are recorded in [docs/production-readiness.md](docs/production-readiness.md). Backend responses include a generated `X-Request-ID` header for request/log correlation; client-supplied IDs are ignored.

## Local Docker Deployment

Docker configuration is provided for local use: a Java 11 non-root backend, a React/Nginx frontend with `/api` proxying, and a persistent H2 TCP database on the private Compose network. See [docs/deployment.md](docs/deployment.md) for environment setup, build/run/stop commands, logs, health checks, and troubleshooting. Docker and Compose were unavailable when the files were prepared, so image builds, container startup, migrations in containers, health checks, and networking are **UNVERIFIED**.

## Environment Variables

`.env.example` documents local values but Spring Boot does not load it automatically. The `dev` profile defaults CORS to `http://localhost:5173`; set `CORS_ALLOWED_ORIGINS` to override it. Export other required values in PowerShell:

```powershell
$env:SERVER_PORT="8080"
$env:DB_URL="jdbc:h2:mem:ecommerce;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
$env:DB_USERNAME="sa"
$env:DB_PASSWORD=""
$env:CORS_ALLOWED_ORIGINS="http://localhost:5173"
$env:JWT_SECRET="replace-with-a-random-secret-at-least-32-characters"
```

The backend uses `dev` by default, `test` for Maven tests, and `prod` when explicitly activated. The `prod` profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER_CLASS_NAME`, and `JWT_SECRET`; it disables the H2 console and Swagger. Only the H2 JDBC driver is currently included, so add and configure a production database driver before deployment.

All JSON success responses use `{ "success": true, "timestamp": "...", "data": ... }`. Error responses retain the existing `{ "timestamp", "status", "error", "message", "fieldErrors" }` shape. Successful deletes remain `204 No Content`.

See [docs/architecture.md](docs/architecture.md), [docs/api-documentation.md](docs/api-documentation.md), [docs/interview-questions.md](docs/interview-questions.md), and [docs/learning-notes.md](docs/learning-notes.md) for the production-readiness design and API details.