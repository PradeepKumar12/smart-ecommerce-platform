# PHASE-2: PRODUCT MODULE

Inspect the repository.

Implement Product Module only.

Entity: Product

Fields:

- id
- name (required, 2-150 chars)
- description (max 1000 chars)
- price (BigDecimal, > 0, DECIMAL(19,2))
- stockQuantity (integer, >= 0)
- createdAt
- updatedAt

Create:

- Entity
- DTOs (CreateRequest, UpdateRequest, Response; never expose the entity)
- Repository
- Service
- Controller
- Mapper

Implement APIs:

- POST /api/products
- GET /api/products
- GET /api/products/{id}
- PUT /api/products/{id}
- DELETE /api/products/{id}

Add:

- Validation
- Global Exception Handling (one consistent error response shape)
- Flyway Migration (V2, MySQL-compatible)
- JUnit Tests
- Mockito Tests
- Controller tests (happy path, validation, not found)

Do not use float or double for money.

Update README and docs/api-documentation.md.

Stop after Product Module.
