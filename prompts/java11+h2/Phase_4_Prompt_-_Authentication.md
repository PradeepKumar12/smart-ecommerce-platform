# PHASE-4: AUTHENTICATION

Implement Authentication.

Requirements:

- Spring Security (stateless sessions)
- JWT Authentication
- Login API
- Token Generation
- Token Validation
- JWT_SECRET loaded from an environment variable. Fail startup if it is missing or too short (min 32 bytes).
- Token expiry configurable (JWT_EXPIRATION_MS).
- Roles: ROLE_CUSTOMER, ROLE_SELLER, ROLE_ADMIN. Token carries the role.

Create:

- POST /api/auth/login
- POST /api/auth/register (creates ROLE_CUSTOMER only)
- GET /api/auth/me (current user)

Secure:

- Product Create
- Product Update
- Product Delete
  (for now: any authenticated user with ROLE_ADMIN. Sellers get ownership-based access in Phase 12.)
- User read APIs (Get User By Id, Get All Users): self or ADMIN only

Allow:

- GET Product APIs
- /api/auth/**
- /api/health

Rules:

- Return 401 for missing or invalid token and 403 for wrong role, using the common error response shape.
- Same generic message for wrong email or wrong password.
- Never log tokens or passwords.
- Do not disable security to fix errors.

Add:

- Security Tests
- Unauthorized Tests (401, 403, expired token, tampered token)

Update documentation (.env.example gets JWT_SECRET placeholder).

Stop after Authentication.
