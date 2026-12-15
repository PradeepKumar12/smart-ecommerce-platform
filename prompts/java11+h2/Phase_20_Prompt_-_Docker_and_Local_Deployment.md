# PHASE-20: DOCKER AND LOCAL DEPLOYMENT

Check whether Docker is installed. If not, prepare the files, mark every step as UNVERIFIED, and do not claim it works.

Create:

- backend/Dockerfile (multi-stage, Java 11 runtime, non-root user)
- frontend/Dockerfile (multi-stage build, served by nginx, /api proxied to backend)
- docker-compose.yml (backend, frontend, local database)
- .dockerignore files
- Environment configuration through .env (never committed) and .env.example
- Health checks for each service
- Container networking notes

Rules:

- No secrets in images or compose file. JWT_SECRET, ADMIN_PASSWORD come from the environment.
- Free local tools only. No cloud services.
- If MySQL is added, create a separate profile and test the Flyway migrations on it. Report anything that fails.

Document: build, run, stop, logs, troubleshooting in README.md and docs/deployment.md.

Stop after Docker Setup.
