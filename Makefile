# Build and start patient-service and Postgres
up:
	docker compose up -d --build

# Stop everything and delete the database
down:
	docker compose down --volumes

# Follow patient-service logs
logs-patient-service:
	docker compose logs -f patient-service

# Follow all logs
logs:
	docker compose logs -f