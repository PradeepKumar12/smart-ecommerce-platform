# PHASE-1: PROJECT BOOTSTRAP

Inspect the repository first. Do not regenerate anything that already exists.

Create the initial backend inside `backend/` using:

- Java 11
- Spring Boot 2.7.x (pin the latest 2.7.x patch)
- Maven
- H2 Database (file mode, MODE=MySQL)
- Flyway

Package: `com.pradeep.ecommerce`

Create:

- backend/pom.xml
- backend/src/main/resources/application.yml (+ application-dev.yml, application-test.yml)
- .gitignore (target/, node_modules/, .env, data/, *.log, IDE files)
- .env.example (placeholders only, no real values)
- README.md
- docs/ (requirements.md, architecture.md, learning-notes.md, interview-questions.md)
- Basic package structure (config, common, exception only for now)

Rules:

- H2 console disabled by default, enabled only in the dev profile.
- Flyway baseline migration V1 must be valid MySQL-compatible SQL.
- Do not hardcode any secret or password.

Add:

- GET /api/health (returns status and timestamp)
- Smoke Test (context loads, health returns 200)

Run `mvn clean verify` from backend/ and report the real result.

Update documentation.

Stop after bootstrap is complete.
