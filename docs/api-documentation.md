# API Documentation

The development profile exposes Swagger UI at `/swagger-ui.html` and the OpenAPI document at `/v3/api-docs`. Swagger is disabled by default outside development. The backend returns JSON success envelopes and unwrapped error responses; successful delete operations return `204 No Content`.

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

## Endpoints

| Method | Path | Access |
|---|---|---|
| GET | `/api/health` | Public |
| POST | `/api/auth/register` | Public; creates a customer |
| POST | `/api/auth/login` | Public |
| GET | `/api/products` | Public; legacy unbounded list |
| GET | `/api/products/{id}` | Public |
| GET | `/api/products/search` | Public; paginated search |
| POST | `/api/products` | ADMIN |
| PUT | `/api/products/{id}` | ADMIN |
| DELETE | `/api/products/{id}` | ADMIN; `204` |
| GET | `/api/users/{id}` | Authenticated owner |
| GET | `/api/users` | ADMIN |
| GET | `/api/cart` | Authenticated owner |
| POST | `/api/cart/items` | Authenticated owner |
| PUT | `/api/cart/items/{productId}` | Authenticated owner |
| DELETE | `/api/cart/items/{productId}` | Authenticated owner |
| POST | `/api/orders/checkout` | Authenticated owner |
| GET | `/api/orders` | Authenticated owner |
| GET | `/api/orders/{id}` | Authenticated owner |
| PUT | `/api/orders/{id}/status` | Authenticated owner may cancel a pending order; ADMIN may advance eligible states on any order |
| POST | `/api/payments` | Authenticated order owner |
| POST | `/api/payments/{orderId}/retry` | Authenticated order owner |
| POST | `/api/payments/{orderId}/refund` | Authenticated order owner |
| GET | `/api/payments/{orderId}` | Authenticated order owner |

For protected routes, send `Authorization: Bearer <token>`. Login response data includes `token`, `tokenType`, `email`, and `role`.

## Product search

`GET /api/products/search` accepts optional `name`, `minPrice`, and `maxPrice` filters plus `page`, `size`, `sortBy`, and `sortDirection`. Pagination is zero-based; `size` defaults to 10 and is capped at 100. Sort fields are `name`, `price`, and `createdAt`; direction is `asc` or `desc`.

Example:

```text
GET /api/products/search?name=laptop&minPrice=500&maxPrice=1500&page=0&size=10&sortBy=price&sortDirection=asc
```

Response pagination fields are inside `data`: `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`.

## Error statuses

- `400`: malformed JSON, invalid query/path values, or Bean Validation failure
- `401`: missing/invalid authentication for a protected route or invalid credentials
- `403`: authenticated user lacks the required role
- `404`: resource missing or not owned by the caller
- `409`: duplicate data, insufficient inventory, payment conflict, or invalid order status transition
- `500`: unexpected server error with a generic client message
