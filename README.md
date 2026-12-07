# patient-service

A Spring Boot service backed by PostgreSQL. The app and the database run in Docker Compose.

## Prerequisites

- Docker with Docker Compose
- `make` (optional, for the shortcuts below)

You don't need to build the app first. The Docker image compiles it from source.

## Running the app

Each task can be run with `make` or with `docker compose` directly.

| Task | make | docker compose |
|---|---|---|
| Build and start the app and Postgres | `make up` | `docker compose up -d --build` |
| Stop everything and delete the database | `make down` | `docker compose down --volumes` |
| Follow logs from all services | `make logs` | `docker compose logs -f` |
| Follow patient-service logs only | `make logs-patient-service` | `docker compose logs -f patient-service` |

The app runs at http://localhost:8080 and Postgres at `localhost:5432` (database `patientdb`, user and password `postgres`).

To stop following logs, press `Ctrl+C`. The containers keep running.
