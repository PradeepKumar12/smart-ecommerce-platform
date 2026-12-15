# Implemented Bootstrap Requirements

- Java 11, Spring Boot 2.7.18, Maven, H2, and Flyway provide the local backend.
- The default development database is file-based H2 in MySQL compatibility mode; tests use an isolated in-memory H2 database in the same mode.
- Flyway applies the existing versioned migrations and Hibernate validates the schema.
- `GET /api/health` returns the established success response with status and timestamp.
- The H2 console is disabled by default and can be enabled in the development profile.
- `JWT_SECRET` is supplied by the environment for development and production.

## Migration limitation

The existing V1 uses H2 identity syntax and is not directly compatible with MySQL. It is not rewritten because that would invalidate Flyway checksums for existing databases.
