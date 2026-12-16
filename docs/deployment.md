# Local Docker Deployment

## Status

Docker and Docker Compose were not installed or available on `PATH` when this configuration was prepared. All image builds, Compose validation, container startup, health checks, database migrations, API proxying, and persistent-volume behavior are **UNVERIFIED**. No claim is made that the containers have been built or run.

The setup uses a local H2 TCP server and persistent named volume; it does not add MySQL or cloud services. The existing initial Flyway migration uses H2 identity syntax and is not known to be MySQL-compatible, so no MySQL profile or migration was introduced.

The application verification run for this phase passed `mvn clean verify` (143 tests) and frontend tests (34), build, and lint. These run outside Docker and do not verify container images or networking.

The backend generates an `X-Request-ID` response header and writes the generated value as `request_id` in its console log pattern. Client-provided request IDs are not trusted. For the Phase 21 production checklist and outstanding deployment prerequisites, see [production-readiness.md](production-readiness.md).

## Prerequisites and environment

Install Docker Desktop or another local Docker Engine with Docker Compose v2. From the repository root, copy `.env.example` to `.env` and set `JWT_SECRET` to a cryptographically random value of at least 32 UTF-8 bytes. `ADMIN_EMAIL` and `ADMIN_PASSWORD` are optional; set both only when provisioning a local admin account. Never commit `.env`.

The H2 service is for local development only. It accepts TCP connections on the private Compose network, uses the default `sa` account with an empty password, and does not publish its database port to the host. Do not expose this database service outside the local Compose network or reuse it as a production database.

## Build and start

```powershell
docker compose up --build -d
docker compose ps
```

Open the frontend at `http://localhost:8081` by default. Change `FRONTEND_PORT` in `.env` if that host port is occupied. Nginx serves the built React application and proxies `/api/` to the backend service. The backend and H2 database are not published as host ports.

Compose starts the backend after the H2 TCP port is healthy, and starts the frontend after the backend health endpoint responds. Flyway applies migrations when the backend connects to the persistent H2 database for the first time.

## Logs and health

```powershell
docker compose ps
docker compose logs -f database
docker compose logs -f backend
docker compose logs -f frontend
```

The database health check executes `SELECT 1` over H2 TCP. The backend check requests `/api/health`; the frontend check requests the Nginx root page. These checks are configuration only until run with Docker.

## Stop and persistence

```powershell
docker compose down
```

The named `h2-data` volume is retained by default, so data and Flyway history remain across container recreation. To intentionally remove the local database and all its data, use `docker compose down --volumes`; this is destructive.

## Troubleshooting

- If Compose reports that `JWT_SECRET` is missing, verify `.env` exists in the repository root and contains a random secret of at least 32 UTF-8 bytes.
- If the frontend port is occupied, set another `FRONTEND_PORT` in `.env` and recreate the stack.
- If services remain unhealthy, inspect `docker compose logs database backend frontend`; confirm the Docker Engine is running and that local resources are sufficient.
- Database connections in this local Compose setup use the H2 `sa` account with an empty password. The Compose backend URL targets the internal H2 service, not the host machine.
- To reset a failed local migration experiment, first stop services, then remove `h2-data` with `docker compose down --volumes`; this permanently deletes the local database.

## Verification checklist

Run these checks after Docker becomes available; results are currently **UNVERIFIED**:

```powershell
docker compose config
docker compose build
docker compose up -d
docker compose ps
Invoke-WebRequest http://localhost:8081/api/health
docker compose down
```
