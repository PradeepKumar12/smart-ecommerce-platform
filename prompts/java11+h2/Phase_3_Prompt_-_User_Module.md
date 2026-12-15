# PHASE-3: USER MODULE

Implement User Module.

Fields:

- id
- firstName
- lastName
- email
- password (stored as BCrypt hash only)
- role
- createdAt

Role: enum with CUSTOMER, SELLER, ADMIN. Public registration always creates CUSTOMER. The client can never choose the role.

Create:

- Entity
- DTOs (response DTO must never contain password)
- Repository
- Service
- Controller

Implement:

- Register User
- Get User By Id
- Get All Users

Password:

- BCrypt hashing
- Use spring-security-crypto only. Do NOT add spring-boot-starter-security yet (it would lock every endpoint before Phase 4).

Validation:

- Unique Email (case-insensitive, 409 on duplicate)
- Email Format
- Password minimum length and complexity
- Name length limits

Database: Flyway migration with a unique index on email.

Add Unit Tests (happy, validation, duplicate email, not found, password never returned).

Update documentation.

Note: Get User By Id and Get All Users are temporarily open. Phase 4 must restrict them.

Stop after User Module.
