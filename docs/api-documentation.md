# API Documentation

The development profile exposes Swagger UI at `/swagger-ui.html` and the OpenAPI document at `/v3/api-docs`. Swagger is disabled by default outside development. The backend returns JSON success envelopes and unwrapped error responses; product deletion returns `204 No Content`, while cart item deletion returns the updated cart.

## Response formats

Successful response:

```json
{
  "success": true,
  "timestamp": "2026-03-01T10:00:00Z",
  "data": {
    "id": 17
  }
}
```

Validation/domain error:

```json
{
  "timestamp": "2026-03-01T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {
    "name": "Name is required"
  }
}
```

The frontend Axios response interceptor extracts `data` from successful envelopes. It does not modify error payloads.

Every backend response includes a generated `X-Request-ID` header. The value is also added to the backend's `request_id` logging field; callers cannot choose the ID. Browser clients may read the response header because it is exposed through CORS for configured origins. Include the ID when reporting a problem so operators can correlate it with application logs.

The dev-profile OpenAPI document describes JWT bearer authentication using the `bearerAuth` HTTP security scheme. Send `Authorization: Bearer <token>` for protected endpoints. OpenAPI and Swagger UI are disabled outside development.

## Endpoints

| Method | Path | Access |
|---|---|---|
| GET | `/api/health` | Public |
| POST | `/api/auth/register` | Public; creates a customer |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated current user |
| GET | `/api/products` | Public; legacy unbounded list, or paginated search when a recognized search parameter is supplied |
| GET | `/api/products/{id}` | Public |
| GET | `/api/products/search` | Public; paginated search |
| POST | `/api/products` | ADMIN |
| PUT | `/api/products/{id}` | ADMIN |
| DELETE | `/api/products/{id}` | ADMIN; `204` |
| GET | `/api/users/{id}` | Authenticated owner or ADMIN |
| GET | `/api/users` | ADMIN |
| GET | `/api/cart` | Authenticated owner |
| POST | `/api/cart/items` | Authenticated owner |
| PUT | `/api/cart/items/{productId}` | Authenticated owner |
| DELETE | `/api/cart/items/{productId}` | Authenticated owner |
| POST | `/api/orders/checkout` | Authenticated owner |
| GET | `/api/orders` | Authenticated owner |
| GET | `/api/orders/{id}` | Authenticated owner |
| PUT | `/api/orders/{id}/status` | Authenticated owner may cancel a pending or confirmed order; ADMIN may advance or cancel eligible states on any order |
| POST | `/api/payments` | Authenticated order owner |
| POST | `/api/payments/{orderId}/retry` | Authenticated order owner |
| POST | `/api/payments/{orderId}/refund` | ADMIN, for any order |
| GET | `/api/payments/{orderId}` | Authenticated order owner |

### Admin APIs

Every `/api/admin/**` route requires `ROLE_ADMIN`.

| Method | Path | Description |
|---|---|---|
| GET | `/api/admin/customers?page=0&size=20` | Paginated customer list |
| GET | `/api/admin/customers/{userId}` | Customer details |
| PUT | `/api/admin/customers/{userId}/status` | Enable or disable a customer |
| GET | `/api/admin/sellers?page=0&size=20` | Paginated seller list |
| GET | `/api/admin/sellers/{userId}` | Seller details |
| PUT | `/api/admin/sellers/{userId}/status` | Activate or suspend a seller |
| GET | `/api/admin/products?page=0&size=20` | Paginated product list |
| GET | `/api/admin/products/{productId}` | Product details |
| PUT | `/api/admin/products/{productId}/status` | Enable or disable a product |
| DELETE | `/api/admin/products/{productId}` | Delete a product |
| GET | `/api/admin/orders?page=0&size=20&status=&from=&to=` | Filtered paginated orders |
| GET | `/api/admin/orders/{orderId}` | Order details |
| GET | `/api/admin/inventory/low-stock?page=0&size=20&threshold=10` | Paginated platform low-stock list |
| GET | `/api/admin/payments?page=0&size=20&status=&operation=&from=&to=` | Filtered paginated payments |
| POST | `/api/admin/payments/{orderId}/refund` | Refund through the existing idempotent Phase 8 service |
| GET | `/api/admin/reports/sales` | Gross, refund, net, daily, monthly and per-seller sales |

The first admin is created once at startup only when both `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set. Public registration never creates administrators. Disabled users cannot obtain or retain authenticated access. An administrator cannot disable their own account. Mutating admin actions are persisted in `admin_audit_logs` with actor email, action, target and timestamp, not passwords or request secrets.

The Phase 15 browser console at `/admin/login` consumes these endpoints through the shared authenticated API client. Management lists expose the backend's `content`, `page`, `size`, `totalElements`, and `totalPages` fields to drive server-side pagination. Order and payment filters use the documented status/operation values and ISO `from`/`to` dates. Refunds send an `Idempotency-Key` header and require an in-product confirmation; frontend role checks do not replace backend authorization.

### Seller APIs

All `/api/seller/**` routes require `ROLE_SELLER`, except public `POST /api/seller/register`.

| Method | Path | Access |
|---|---|---|
| POST | `/api/seller/register` | Public; creates SELLER and ACTIVE profile |
| GET | `/api/seller/profile` | Seller |
| PUT | `/api/seller/profile` | Seller |
| GET | `/api/seller/products` | Seller; own products only |
| POST | `/api/seller/products` | Seller; own products only |
| GET | `/api/seller/products/{productId}` | Seller; own product only |
| PUT | `/api/seller/products/{productId}` | Seller; own product only |
| DELETE | `/api/seller/products/{productId}` | Seller; own product only |
| PUT | `/api/seller/inventory/{productId}` | Seller; own inventory only |
| GET | `/api/seller/inventory/low-stock?threshold=10` | Seller; own inventory only |
| GET | `/api/seller/orders` | Seller; own order items only |
| GET | `/api/seller/orders/{orderId}` | Seller; own order items only |
| GET | `/api/seller/sales` | Seller; verified paid, non-cancelled sales |
| GET | `/api/seller/earnings` | Seller; gross, refunds, net |

Seller ownership failures return `404`, not `403`, to avoid resource-ID disclosure. Suspended sellers receive `409` for product and inventory writes. Sales exclude cancelled and unpaid orders. Net revenue subtracts distinct refund records once and allocates a mixed-order refund by the seller's share of the order subtotal.

For protected routes, send `Authorization: Bearer <token>`. Login response data includes `token`, `tokenType`, `email`, and `role`.
`GET /api/auth/me` returns the authenticated user's DTO in the existing success envelope. The token lifetime uses `JWT_EXPIRATION_MS` when set; otherwise `JWT_EXPIRATION_MINUTES` defaults to 60. User roles in responses remain `CUSTOMER`, `SELLER`, or `ADMIN`; Spring Security authorities use the `ROLE_` prefix.

Both registration endpoints require a password of 8-72 characters containing an uppercase letter, a lowercase letter, a digit, and a symbol. This rule applies to registration, not login for existing accounts. Passwords are stored as BCrypt hashes and are omitted from user responses. Email addresses are checked case-insensitively.

## Cart

The authenticated principal determines the cart owner; requests do not select a user. `GET /api/cart` creates an empty cart if necessary. Add an item with `{"productId":1,"quantity":2}`; update its quantity with `{"quantity":3}`. Update and delete paths use the product ID, not the cart-item ID. They return `404` when that product is not in the caller's cart, including when it exists only in another user's cart.

An add for an existing product increases its quantity. Positive quantities are required (`400` otherwise), and the resulting quantity may not exceed current stock (`409`); a missing product returns `404`. These checks do not reserve stock, so checkout must verify stock again. Responses retain the existing success envelope, with `data.items` containing `price`, `quantity`, and `subtotal`, and `data.total` containing the sum of subtotals. Prices reflect the current product price.

## Orders

`POST /api/orders/checkout` checks out the authenticated user's cart and returns `201` with the order and a `Location` header. Empty carts return `400`; insufficient stock returns `409`. Checkout snapshots each product ID, name, current unit price, quantity and `subtotal`; the server computes `totalAmount`. Stock deductions, order creation and cart clearing commit together. `GET /api/orders` lists only the caller's orders, newest first; `GET /api/orders/{id}` returns `404` for missing or unowned orders.

An owner may change a pending or confirmed order to `CANCELLED`. An administrator may also advance `PENDING` to `CONFIRMED`, `CONFIRMED` to `SHIPPED`, and `SHIPPED` to `DELIVERED`. Other transitions, including a request to repeat the current status, return `409`. Status changes are serialized per order so cancellation restores inventory once. Cancelling an order does not automatically refund a simulated payment.

Checkout's conditional stock update rejects insufficient inventory with `409` and identifies the product. Cancellation also returns `409` if restoring stock would exceed the integer capacity. A transactional inventory ledger records stock changes internally; this phase does not add a movement-history API.

## Payments

Send `Idempotency-Key` on initiation, retry, and refund. For compatibility, the `idempotencyKey` JSON field is also supported; when both are supplied they must match. Keys are 1-100 ASCII letters, digits, hyphens, or underscores. Missing, invalid, or mismatched keys return `400`. Keys are scoped to the order; replaying the same operation returns the original result, while reuse for another operation returns `409`.

Initiate with `{"orderId":1,"simulationMode":"SUCCESS"}` or use `FAILED` for a deterministic decline. The authenticated order owner may initiate only a pending order and retry only a failed latest attempt with `{"simulationMode":"SUCCESS"}` or `{"simulationMode":"FAILED"}`. Payment amounts come from the order. Success confirms the order atomically. An administrator can refund a successful latest attempt with a header and no body. Responses include status, amount, operation, key, failure reason, and timestamps. Missing or unowned orders return `404`; invalid transitions return `409`.

Attempts and refunds are separate records: the refund record is `REFUNDED`, and the original `SUCCESS` remains unchanged so its original response can be replayed. Cancellation does not refund and refund does not cancel an order. Historical successful payments on pending orders are not reconciled by V9.

The customer frontend creates an order first, then offers a simulated payment using the header. It saves unconfirmed payment attempts in tab-scoped session storage and retries with the original key and outcome. Order creation has no idempotency key; after an uncertain checkout response, check order history before retrying. Clearing storage or changing devices loses the locally saved payment attempt.

## Notifications

There are no notification endpoints. Committed checkout, status changes, successful payments, and refunds generate simulated records in `notifications`; payment failures do not currently generate a notification. Writing a notification is best-effort after commit and cannot roll back the originating API operation.

## Product validation

Product creation and full updates require a name of 2-150 characters after trimming, a positive price with at most two decimal places, and a nonnegative integer stock quantity. Description is optional and limited to 1000 characters. Existing zero-price or one-character-name records remain readable but must satisfy these rules when updated. Flyway V7 widens product fields and the order-item name snapshot without changing earlier migrations.

## Product search

`GET /api/products/search` accepts optional `name` (up to 150 characters), `minPrice`, and `maxPrice` filters plus `page`, `size`, `sort`, `sortBy`, and `sortDirection`. The same parameters work on `/api/products`; any one of them selects a paginated response. With no recognized search parameters, `/api/products` retains its existing unbounded array response, even if unrelated parameters are supplied. Name matching is case-insensitive and treats `%`, `_`, and `!` literally.

Pagination is zero-based; `size` defaults to 10 and must be 1-100. `sort=field,direction` supports `name`, `price`, and `createdAt` with direction `asc` or `desc`. Alternatively, the existing `sortBy` and `sortDirection` parameters may be used. Mixing the two forms or providing invalid values returns `400`. Defaults are `page=0`, `size=10`, and `sort=name,asc`; product ID is an ascending tiebreaker. Invalid or inverted price ranges return `400`.

Example:

```text
GET /api/products?name=laptop&minPrice=500&maxPrice=1500&page=0&size=10&sort=price,asc
```

Response pagination fields are inside `data`: `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`.

## Error statuses

- `400`: malformed JSON, invalid query/path values, or Bean Validation failure
- `401`: missing/invalid authentication for a protected route or invalid credentials
- `403`: authenticated user lacks the required role
- `404`: resource missing or not owned by the caller
- `409`: duplicate data, insufficient inventory, payment conflict, or invalid order status transition
- `500`: unexpected server error with a generic client message
