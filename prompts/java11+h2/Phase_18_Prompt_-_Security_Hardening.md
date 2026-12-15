# PHASE-18: SECURITY HARDENING

Review and fix:

- JWT validation (algorithm, expiry, signature, secret strength, role claim)
- Password security (BCrypt strength, no password in responses or logs)
- Role-based authorization on every endpoint
- Seller ownership validation
- Input validation and safe error handling (no stack traces or SQL in responses)
- CORS configuration (explicit allowed origins from environment, no wildcard with credentials)
- CSRF review (document why stateless JWT APIs can keep CSRF disabled)
- Sensitive data protection (logs, DTOs, notifications)
- Login rate limiting or lockout (simple in-memory, free)
- Security headers
- H2 console disabled outside dev
- Dependency vulnerability review (OWASP Dependency-Check or `npm audit`). Report Spring Boot 2.7 end-of-support as a known risk. Do not upgrade without approval.

Add Security Tests: tampered/expired token, wrong role, IDOR attempts, mass assignment (role in register body), brute-force limit.

Generate docs/security-review.md.

Stop after Security Hardening.
