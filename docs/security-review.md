# Phase 18 — Security Hardening Review

**Date:** 2026-12-16
**Project:** Smart E-Commerce Platform
**Runtime:** Java 11, Spring Boot 2.7.18

## Summary

Security hardening is implemented and covered by focused regression tests. Spring Boot remains on 2.7.18 as required; this release line is past open-source support and must be upgraded only through an approved modernization task. This review is not a production-readiness certification.

## Controls Reviewed and Applied

| Area | Result |
|---|---|
| JWT | Requires an environment-provided secret of at least 32 UTF-8 bytes; pins accepted signatures to HS256; JJWT validates signature and expiry; authentication uses the persisted account role and enabled status. |
| Passwords | BCrypt encoder strength is 12, and requests reject passwords exceeding 72 UTF-8 bytes to avoid bcrypt truncation. Login errors are generic, registration assigns `CUSTOMER` server-side, and user/auth response DTOs do not expose stored passwords. |
| Authorization | Security routes have explicit public, role, or authenticated rules, followed by `denyAll` for unmatched routes. Customer cart/order/payment APIs, seller APIs, administrator APIs, public catalog reads, and administrator refund operations have distinct rules. Ownership checks remain in the user/order/seller services. |
| CORS | `CORS_ALLOWED_ORIGINS` is parsed as an exact comma-separated origin allowlist. Wildcard origins are rejected; credentials are disabled; only required methods and headers are allowed. |
| CSRF | Disabled because the API is stateless and authenticates with bearer tokens in the `Authorization` header, not ambient cookies. This relies on clients not moving JWT authentication into cookies; XSS remains a separate risk. |
| Login abuse | In-memory limit of 10 login requests per client IP per 60 seconds; excess requests receive HTTP 429 and `Retry-After: 60`. The map is bounded to 10,000 clients. |
| Response headers | Spring Security's content-type and frame protections are retained; Referrer-Policy and a restrictive Permissions-Policy are added. |
| H2 console | Disabled in test and prod profiles; dev profile is disabled by default and can only be enabled there. |
| Errors and sensitive data | Unexpected API failures return a generic error without exception details; logs record the exception type without the stack trace or raw message. Passwords are absent from response DTOs and application log statements reviewed; simulated notification logs contain event/order identifiers, not recipient addresses or message bodies. |

## Security Test Coverage

Existing and new tests cover expired, tampered, wrong-key, wrong-algorithm, and stale-role JWTs; wrong-role access; user, seller-product, and order ownership boundaries; registration role mass-assignment; password response exclusion and bcrypt byte-length limits; login throttling; CORS allow/deny behavior; response security headers; and generic unexpected-error responses.

## Dependency Review and Remaining Risks

- `npm audit` completed for the frontend dependency tree with **0 reported vulnerabilities**.
- A Java dependency CVE scan was not run; the npm result does not cover Maven dependencies.
- Spring Boot 2.7.18 is past open-source end of support. No framework upgrade was made.
- The login limiter is process-local, resets on restart, and does not coordinate across application instances. Use a shared limiter or gateway protection before multi-instance deployment.
- The limiter keys on the servlet remote address. Reverse-proxy deployments must configure trusted-proxy handling carefully rather than accepting arbitrary forwarded IP headers.
- The API allows only exact CORS origins. The `dev` profile defaults to `http://localhost:5173`; other runtime environments must configure `CORS_ALLOWED_ORIGINS`. `.env.example` is documentation and is not loaded automatically.
- No penetration test, external scanner, or production deployment validation was performed.

## Verification

Commands and results:

- `backend: mvn.cmd clean verify` — 140 tests passed; 0 failures, errors, or skips.
- `frontend: npm.cmd test` — 34 tests passed across 19 files.
- `frontend: npm.cmd run build` and `npm.cmd run lint` — passed; Oxlint reported no issues.
- `frontend: npm.cmd audit` — 0 vulnerabilities reported.

Maven emitted PKIX certificate-chain warnings while attempting to read metadata from Spring release, snapshot, and milestone repositories. The complete verification still succeeded.
