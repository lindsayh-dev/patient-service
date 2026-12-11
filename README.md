# patient-service

A Spring Boot service backed by PostgreSQL. The app and the database run in Docker Compose.

## Prerequisites

- Docker with Docker Compose
- `make` (optional, for the shortcuts below)

You don't need to build the app first. The Docker image compiles it from source.

## Mock FHIR data

On startup the app loads patients from a mock FHIR data file. The file isn't committed to the repo (it's in `.gitignore`), so add it yourself before building:

1. Put the file in `src/main/resources/`. By default the app looks for `mock-fhir-data.resources`.
2. The file must have one FHIR Patient JSON object per line. Blank lines are skipped.

To use a different file name, change `patient-service.fhir-data-file` in `src/main/resources/application.yaml`. The file is packaged into the app when the image is built, so rebuild (`make up`) after adding or changing it.

## Running the app

Each task can be run with `make` or with `docker compose` directly.

| Task | make | docker compose |
|---|---|---|
| Build and start the app and Postgres | `make up` | `docker compose up -d --build` |
| Stop everything and delete the database | `make down` | `docker compose down --volumes` |
| Follow logs from all services | `make logs` | `docker compose logs -f` |
| Follow patient-service logs only | `make logs-patient-service` | `docker compose logs -f patient-service` |

The app runs at http://localhost:5014 and Postgres at `localhost:5432` (database `patientdb`, user and password `postgres`).

To stop following logs, press `Ctrl+C`. The containers keep running.

## Database diagram

A relational diagram of the database is available in Figma: [Patient Service Database Map](https://www.figma.com/board/fsMiA8uCjDjvRrgAWbVel9/Patient-Service-Database-Map?node-id=0-1&t=jNqY696kZlmObiP3-1).
