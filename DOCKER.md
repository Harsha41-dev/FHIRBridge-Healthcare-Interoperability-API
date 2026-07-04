# Docker Local Setup

FHIRBridge can run locally with Docker Compose using three services:

- `backend` - Spring Boot REST API
- `postgres` - PostgreSQL database used by Flyway and JPA
- `redis` - Redis cache used for Patient and Practitioner by-ID lookups

## Setup

Copy the example environment file and fill in local values:

```bash
cp .env.example .env
```

Set at least:

- `POSTGRES_PASSWORD`
- `JWT_SECRET`
- `SPRING_PROFILES_ACTIVE=prod` for a resume/AWS demo
- `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` only if you intentionally run with the `dev` profile and want a first admin created

For a public resume demo, optionally set:

- `DEMO_DATA_ENABLED=true`
- `DEMO_VISITOR_EMAIL=visitor@fhirbridge.demo`
- `DEMO_VISITOR_PASSWORD=<set-a-demo-password>`

This creates one public demo `INTEGRATION_CLIENT` user, two fake Patients, and `patient_access` rows so any visitor can test read/search APIs without ADMIN credentials.
The seeded data is intentionally small but meaningful: two fake Patients, one demo Practitioner, one completed outpatient visit with observations/condition/medication, and one upcoming appointment.

## Run

```bash
docker compose build
docker compose up -d
docker compose ps
docker compose logs -f backend
```

The API runs at:

```text
http://localhost:8080
```

PostgreSQL and Redis are available only inside the Docker Compose network. They are not published as host ports by default because the backend is the only service public visitors should reach.

Swagger/OpenAPI paths:

```text
http://localhost:8080/v3/api-docs
http://localhost:8080/swagger-ui/index.html
```

## Container Networking

The backend container connects to PostgreSQL using:

```text
postgres:5432
```

It connects to Redis using:

```text
redis:6379
```

Inside a container, `localhost` means that same container, so the backend must use Compose service names to reach the database and cache.

For a one-server EC2 deployment, expose only the backend port in the AWS security group. Do not open PostgreSQL `5432` or Redis `6379` publicly.

## Flyway Verification

Flyway owns schema creation. Hibernate validates the schema instead of creating it.

To inspect applied migrations:

```bash
docker compose exec postgres psql -U fhirbridge -d fhirbridge -c "SELECT installed_rank, version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
```

To verify the PostgreSQL appointment partial unique index:

```bash
docker compose exec postgres psql -U fhirbridge -d fhirbridge -c "SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'appointments';"
```

The appointment index should include `practitioner_id`, `start_time`, and a condition for `status = 'BOOKED'`.

## Redis Verification

Check Redis:

```bash
docker compose exec redis redis-cli ping
```

Inspect local demo keys:

```bash
docker compose exec redis redis-cli SCAN 0
```

Use `SCAN` for local inspection instead of `KEYS *`.

## Tests

Run tests separately from Docker image packaging:

```bash
mvn test
```

The Dockerfile uses `-DskipTests` during image build so image packaging stays fast and predictable.

## Stop

Stop containers while keeping PostgreSQL data:

```bash
docker compose down
```

Reset local data completely:

```bash
docker compose down -v
```

The `-v` flag deletes the `postgres_data` volume.
