# FHIRBridge

**Healthcare Interoperability REST API built with Java, Spring Boot, PostgreSQL, Redis, JWT, Docker, and simplified FHIR R4-style resources.**

![Java 17](https://img.shields.io/badge/Java-17-blue)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen)
![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-blue)
![Redis](https://img.shields.io/badge/Cache-Redis-red)
![FHIR R4 Style](https://img.shields.io/badge/FHIR-R4%20Style-purple)
![Docker](https://img.shields.io/badge/Docker-Compose-blue)

## Overview

FHIRBridge is an educational backend software engineering project that demonstrates how healthcare systems can exchange patient and clinical data through consistent REST APIs.

The project implements a practical subset of simplified FHIR R4-style resources and covers the backend areas that usually matter in Java placement interviews:

- REST API design with Spring Boot
- DTO mapping instead of exposing JPA entities
- JWT authentication with role-based access control
- Patient-level resource authorization
- PostgreSQL schema migrations using Flyway
- Redis-backed caching for selected read endpoints
- Bucket4j rate limiting for integration clients
- Idempotent POST handling for duplicate-safe retries
- Metadata-only audit logging
- Swagger/OpenAPI documentation
- JUnit, Mockito, MockMvc, Docker, and GitHub Actions

FHIRBridge is built as one Spring Boot application with clear layers such as controller, service, mapper, repository, and database. It is simple to run, easy to explain, and still shows practical backend engineering.

## Disclaimer

FHIRBridge is an educational software engineering project and is not a certified production medical system. It uses fake/synthetic patient data to demonstrate backend engineering and FHIR-style interoperability concepts.

## Live Demo

Live Swagger UI:

```text
Live demo link is provided in my resume.
```

The root path `/` redirects to Swagger UI so visitors land directly on the API documentation.

Visitor access is read/search only. The visitor login uses the `INTEGRATION_CLIENT` role, which represents an API client with access to selected fake records.

The visitor account cannot create, update, or delete records.

Visitor login:

```text
Email: visitor@fhirbridge.demo
Password: FhirBridgeVisitor2026!
```

Suggested demo flow:

1. Open Swagger UI.
2. Call `POST /api/auth/login`.
3. Log in with the visitor credentials shown above.
4. Copy `accessToken` from the login response.
5. Click **Authorize** in Swagger.
6. Paste `Bearer <accessToken>`.
7. Try `GET /fhir/Patient?name=Aarav&page=0&size=20`.
8. Use the returned Patient `id` with Observation, Condition, MedicationRequest, and Appointment searches.

Useful visitor endpoints:

```text
GET /fhir/Patient?name=Aarav&page=0&size=20
GET /fhir/Practitioner?page=0&size=20
GET /fhir/Appointment?patient={patientId}&page=0&size=20
GET /fhir/Observation?patient={patientId}&page=0&size=20
GET /fhir/Condition?patient={patientId}&page=0&size=20
GET /fhir/MedicationRequest?patient={patientId}&page=0&size=20
```

Write endpoints are restricted to `ADMIN` or `CLINICIAN` roles.

## Demo Data

A demo environment can preload meaningful fake data through environment variables:

```text
DEMO_DATA_ENABLED=true
DEMO_VISITOR_EMAIL=visitor@fhirbridge.demo
DEMO_VISITOR_PASSWORD=<set-a-demo-password>
DEMO_PATIENT_IDENTIFIER=P-DEMO-001
```

The seeded dataset includes:

| Data | Example |
| --- | --- |
| Visitor account | Read/search `INTEGRATION_CLIENT` account |
| Patient 1 | Aarav Sharma, `P-DEMO-001` |
| Patient 2 | Isha Verma, `P-DEMO-002` |
| Practitioner | Dr. Meera Nair, General Medicine |
| Completed visit | Appointment, Encounter, vitals, condition, medication request |
| Upcoming visit | One booked appointment |

The visitor account receives patient access only for the fake demo patients.

## Healthcare Interoperability

Healthcare interoperability means different healthcare systems can exchange and understand data in a predictable way.

For example, a clinic application, hospital system, or external integration client may need to exchange:

- Patient demographics
- Practitioner information
- Appointments
- Encounters
- Observations such as temperature or blood pressure
- Conditions
- Medication requests

FHIRBridge demonstrates this idea with a small, practical, REST-based backend.

## What FHIR Is

FHIR stands for **Fast Healthcare Interoperability Resources**. It is a healthcare data exchange standard from HL7.

FHIR represents healthcare concepts as resources such as:

- Patient
- Practitioner
- Appointment
- Encounter
- Observation
- Condition
- MedicationRequest

FHIRBridge uses simplified FHIR R4-style JSON structures. Full FHIR server features such as CapabilityStatement, resource history, terminology validation, versioning, profiles, and certification behavior are outside the scope of this project.

## Tech Stack

| Area | Technology |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.5 |
| Build tool | Maven |
| REST API | Spring Web |
| Persistence | Spring Data JPA |
| Database | PostgreSQL |
| Migrations | Flyway |
| Security | Spring Security, JWT, BCrypt |
| Validation | Bean Validation |
| Cache | Redis, Spring Cache |
| Rate limiting | Bucket4j |
| API documentation | springdoc OpenAPI, Swagger UI |
| Testing | JUnit 5, Mockito, MockMvc, H2 |
| Packaging | Docker, Docker Compose |
| CI | GitHub Actions |

## Architecture

```mermaid
flowchart TD
    Client[Client or Swagger UI] --> Security[JWT Security Filter]
    Security --> RateLimit[Rate Limit Filter]
    RateLimit --> Controller[REST Controller]
    Controller --> Service[Service Layer]
    Service --> Authz[AuthorizationService]
    Service --> Cache[Patient and Practitioner Cache]
    Service --> Audit[AuditService]
    Service --> Mapper[Mapper]
    Mapper --> Repository[Spring Data Repository]
    Repository --> PostgreSQL[(PostgreSQL)]
    Cache <--> Redis[(Redis)]
```

Request flow:

```text
Client
  -> Controller
  -> Service
  -> Mapper
  -> Repository
  -> PostgreSQL
```

Redis is used beside the service layer for selected by-ID reads.

## Project Structure

```text
src/main/java/com/fhirbridge
  config
  controller
  dto
  entity
  exception
  fhir
  mapper
  repository
  security
  service
  util

src/main/resources/db/migration
src/test/java/com/fhirbridge
Dockerfile
docker-compose.yml
.github/workflows/ci.yml
```

## Security Model

FHIRBridge uses JWT authentication and RBAC.

| Role | Main permissions |
| --- | --- |
| `ADMIN` | Manage users, create Patients and Practitioners, access audit logs, read all supported resources |
| `CLINICIAN` | Access permitted patients, create clinical workflow records, finish Encounters |
| `INTEGRATION_CLIENT` | A trusted external API client that can read/search approved FHIR data for assigned patients |

There is no public registration endpoint. Users are created by an admin because this project represents a managed healthcare integration backend, not a public signup application.

In the deployed demo, the visitor login uses this role so the API can be explored safely without exposing admin or clinician write permissions.

## Authentication

Login endpoint:

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "<configured-user-email>",
  "password": "<configured-password>"
}
```

Response contains a JWT access token:

```json
{
  "accessToken": "<jwt-access-token>",
  "tokenType": "Bearer",
  "userId": 1,
  "email": "visitor@fhirbridge.demo",
  "role": "INTEGRATION_CLIENT"
}
```

Protected requests use:

```http
Authorization: Bearer <accessToken>
```

Passwords are stored using BCrypt. Patient permissions are not stored inside the JWT.

## Resource-Level Authorization

FHIRBridge uses roles plus patient-level access checks.

The `patient_access` table controls whether a clinician or integration client can access a specific patient's records. This prevents simple URL guessing from exposing another patient's data.

Example:

```text
Role check:
  INTEGRATION_CLIENT may call /fhir/Patient/{id}

Resource check:
  user must have patient_access for that Patient
```

Admin users can access all supported resources.

## Supported FHIR-Style Resources

| Resource | Supported operations |
| --- | --- |
| Patient | Create, get by ID, search by name/identifier/birth date |
| Practitioner | Create, get by ID, list/search by specialization |
| Appointment | Create, get by ID, search by patient or practitioner |
| Encounter | Create from booked appointment, get by ID, search by patient, finish |
| Observation | Create, get by ID, search by patient |
| Condition | Create, get by ID, search by patient |
| MedicationRequest | Create, get by ID, search by patient, idempotent replay |

## API Endpoints

### Patient

```http
POST /fhir/Patient
GET /fhir/Patient/{id}
GET /fhir/Patient?name=Aarav&page=0&size=20
GET /fhir/Patient?identifier=P10010&page=0&size=20
GET /fhir/Patient?birthdate=2002-05-14&page=0&size=20
```

Example response:

```json
{
  "resourceType": "Patient",
  "id": "10",
  "identifier": [
    {
      "system": "https://fhirbridge.demo/patient-id",
      "value": "P10010"
    }
  ],
  "name": [
    {
      "family": "Sharma",
      "given": ["Aarav"]
    }
  ],
  "gender": "male",
  "birthDate": "2002-05-14"
}
```

### Practitioner

```http
POST /fhir/Practitioner
GET /fhir/Practitioner/{id}
GET /fhir/Practitioner?page=0&size=20
GET /fhir/Practitioner?specialization=General%20Medicine&page=0&size=20
```

### Appointment

```http
POST /fhir/Appointment
GET /fhir/Appointment/{id}
GET /fhir/Appointment?patient=10&page=0&size=20
GET /fhir/Appointment?practitioner=5&page=0&size=20
```

Appointment conflict rule:

```text
existing.start < requested.end
AND existing.end > requested.start
```

The database also has a PostgreSQL partial unique index for exact-start booked appointments:

```sql
CREATE UNIQUE INDEX uk_appointments_booked_practitioner_start
ON appointments (practitioner_id, start_time)
WHERE status = 'BOOKED';
```

### Encounter

```http
POST /fhir/Encounter
GET /fhir/Encounter/{id}
GET /fhir/Encounter?patient=10&page=0&size=20
PUT /fhir/Encounter/{id}/finish
```

Clinical workflow:

```text
Appointment BOOKED
  -> Encounter IN_PROGRESS
  -> Observation / Condition / MedicationRequest
  -> Encounter FINISHED
  -> Appointment FULFILLED
```

### Observation

```http
POST /fhir/Observation
GET /fhir/Observation/{id}
GET /fhir/Observation?patient=10&page=0&size=20
```

Supported examples include body temperature, pulse, body weight, and blood pressure. Code/display values are kept simple instead of connecting to a full terminology server.

### Condition

```http
POST /fhir/Condition
GET /fhir/Condition/{id}
GET /fhir/Condition?patient=10&page=0&size=20
```

### MedicationRequest

```http
POST /fhir/MedicationRequest
GET /fhir/MedicationRequest/{id}
GET /fhir/MedicationRequest?patient=10&page=0&size=20
```

MedicationRequest records a clinician-entered medication request. It is not a medicine recommendation engine and does not check dosage safety or drug interactions.

## FHIR Search and Bundle Responses

Search endpoints return a simplified FHIR-style Bundle:

```json
{
  "resourceType": "Bundle",
  "type": "searchset",
  "total": 1,
  "page": 0,
  "size": 20,
  "totalPages": 1,
  "entry": [
    {
      "resource": {
        "resourceType": "Patient",
        "id": "10"
      }
    }
  ]
}
```

Supported parameters:

| Resource | Parameters |
| --- | --- |
| Patient | `name`, `identifier`, `birthdate`, `page`, `size` |
| Practitioner | `specialization`, `page`, `size` |
| Appointment | `patient`, `practitioner`, `page`, `size` |
| Encounter | `patient`, `page`, `size` |
| Observation | `patient`, `page`, `size` |
| Condition | `patient`, `page`, `size` |
| MedicationRequest | `patient`, `page`, `size` |

Search behavior:

- Search endpoints return Bundles.
- Empty search results return `200 OK` with `total = 0`.
- Direct missing resource lookups return `404`.
- Patient search supports one main search parameter at a time.
- FHIR date prefixes such as `ge`, `le`, `gt`, and `lt` are out of scope for this simplified search layer.

## OperationOutcome Errors

Errors are returned as simplified FHIR-style OperationOutcome responses:

```json
{
  "resourceType": "OperationOutcome",
  "issue": [
    {
      "severity": "error",
      "code": "not-found",
      "diagnostics": "Patient not found"
    }
  ]
}
```

| HTTP status | Code | Meaning |
| --- | --- | --- |
| 400 | `invalid` | Validation error, malformed JSON, or bad business request |
| 401 | `login` | Missing or invalid authentication |
| 403 | `forbidden` | Role or patient-level access denied |
| 404 | `not-found` | Specific resource does not exist |
| 409 | `conflict` | Duplicate identifier or conflicting operation |
| 429 | `throttled` | Rate limit exceeded |
| 500 | `exception` | Unexpected server error |

HTTP status codes still matter because clients use them for high-level control flow. OperationOutcome adds a structured FHIR-style body for diagnostics.

## Database Schema

Flyway owns schema creation. Hibernate validates the schema at runtime with `ddl-auto=validate`.

Migrations:

| Migration | Purpose |
| --- | --- |
| `V1` | Users |
| `V2` | Patients and patient access |
| `V3` | Practitioners |
| `V4` | Appointments and appointment indexes |
| `V5` | Encounters |
| `V6` | Observations and Conditions |
| `V7` | MedicationRequests |
| `V8` | Idempotency keys |
| `V9` | Audit logs |
| `V10` | Rename Observation column to `observation_value` |

Main tables:

| Table | Purpose |
| --- | --- |
| `users` | Login identities and roles |
| `patients` | Patient demographic data |
| `patient_access` | User-to-patient access grants |
| `practitioners` | Clinical professionals linked to clinician users |
| `appointments` | Scheduled visits |
| `encounters` | Actual clinical interactions |
| `observations` | Measured clinical records |
| `conditions` | Clinical condition records |
| `medication_requests` | Medication request records |
| `idempotency_keys` | Duplicate-safe POST replay tracking |
| `audit_logs` | Metadata-only audit trail |

Important constraints:

- Unique Patient identifier
- Unique Practitioner identifier
- Unique Practitioner license number
- Unique Practitioner user link
- Unique Encounter identifier
- Unique Encounter per Appointment
- Unique `patient_access(user_id, patient_id)`
- Unique `idempotency_keys(user_id, idempotency_key, resource_type)`
- PostgreSQL partial unique index for exact-start booked appointments

## Redis Caching

Redis is used only for two simple by-ID read examples:

| Cache | Key | Endpoint |
| --- | --- | --- |
| `patients` | Patient ID | `GET /fhir/Patient/{id}` |
| `practitioners` | Practitioner ID | `GET /fhir/Practitioner/{id}` |

Default TTL:

```text
10 minutes
```

FHIRBridge keeps caching narrow: searches, Bundles, JWTs, roles, authorization decisions, and patient access grants are not cached.

The deployed Render API uses an Upstash TLS connection with a scoped Redis user. Configure `REDIS_HOST`, `REDIS_PORT`, `REDIS_USERNAME`, `REDIS_PASSWORD`, and `REDIS_SSL_ENABLED=true` as server-side environment variables. The local `.env.example` uses an unauthenticated local Redis connection instead.

Authorization still runs on every request, so cached Patient data does not bypass patient-level access checks.

## Rate Limiting

FHIRBridge rate-limits authenticated `INTEGRATION_CLIENT` requests under `/fhir/**`.

Default rule:

```text
100 requests per minute per integration client user ID
```

When the bucket is empty:

```http
429 Too Many Requests
Retry-After: 60
```

Response body:

```json
{
  "resourceType": "OperationOutcome",
  "issue": [
    {
      "severity": "error",
      "code": "throttled",
      "diagnostics": "Rate limit exceeded"
    }
  ]
}
```

The Bucket4j buckets are stored in memory, so rate limiting is per application instance. The Redis service configured by Docker Compose is used for selected read caching; it does not back these rate-limit buckets. A larger deployment could move limits to API Gateway/WAF or a distributed Redis-backed setup.

## Idempotency

MedicationRequest creation supports an optional idempotency key:

```http
POST /fhir/MedicationRequest
Idempotency-Key: medreq-001
```

Behavior:

- First request creates a MedicationRequest and returns `201 Created`.
- Replay with the same user, key, and resource type returns the existing resource with `200 OK`.
- The idempotency table stores the key, user, resource type, resource ID, and timestamp.

Notes:

- Request-body mismatch detection is outside the current scope.
- Old idempotency keys are kept until cleaned manually.
- Raw idempotency keys are not written to audit logs.

## Audit Logging

FHIRBridge stores metadata-only audit records for important successful actions.

Audit fields:

- actor user ID
- actor email
- actor role
- action
- resource type
- resource ID
- timestamp

Audit logs store metadata, not sensitive payloads:

- patient names or addresses
- diagnoses or symptoms
- observation values
- medication names, dosage, or instructions
- request bodies
- response bodies
- JWTs or authorization headers

Admin endpoint:

```http
GET /api/admin/audit-logs?page=0&size=20
GET /api/admin/audit-logs?action=PATIENT_CREATED
GET /api/admin/audit-logs?resourceType=Patient
```

Audit persistence focuses on successful resource actions. Failed login attempts, validation errors, denied requests, and rate-limit failures are left for future security monitoring.

## Swagger and OpenAPI

Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI JSON:

```text
http://localhost:8080/v3/api-docs
```

Swagger includes JWT Bearer authentication support, so protected endpoints can be tested directly after login.

## Run Locally

Requirements:

- Java 17+
- Maven
- PostgreSQL
- Redis

Example environment:

```text
SPRING_PROFILES_ACTIVE=dev
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/fhirbridge
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=<password>
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_USERNAME=
REDIS_PASSWORD=
REDIS_SSL_ENABLED=false
JWT_SECRET=<long-random-secret-at-least-32-characters>
```

Commands:

```bash
mvn test
mvn spring-boot:run
```

Application URL:

```text
http://localhost:8080/swagger-ui/index.html
```

## Docker Setup

Docker Compose runs:

- `backend`
- `postgres`
- `redis`

Environment file:

```bash
cp .env.example .env
```

Important `.env` values:

```text
POSTGRES_PASSWORD=<local-db-password>
SPRING_PROFILES_ACTIVE=prod
JWT_SECRET=<long-random-secret>
DEMO_DATA_ENABLED=true
DEMO_VISITOR_EMAIL=visitor@fhirbridge.demo
DEMO_VISITOR_PASSWORD=<visitor-demo-password>
```

Start the stack:

```bash
docker compose up -d --build
docker compose ps
docker compose logs -f backend
```

Application URLs:

```text
http://localhost:8080/health
http://localhost:8080/swagger-ui/index.html
```

Inside Docker Compose, the backend connects to:

```text
postgres:5432
redis:6379
```

The backend uses Docker service names instead of `localhost`; inside a container, `localhost` means the backend container itself.

Stop while keeping PostgreSQL data:

```bash
docker compose down
```

Reset local data:

```bash
docker compose down -v
```

Warning: `-v` deletes the PostgreSQL Docker volume.

## GitHub Actions

The CI workflow is in:

```text
.github/workflows/ci.yml
```

It runs on pushes and pull requests to `main`:

```text
checkout
  -> set up Java 17
  -> Maven dependency cache
  -> mvn -B clean verify
  -> docker build -t fhirbridge:test .
```

The automated tests use H2 and an in-memory test cache, so CI can run without starting PostgreSQL or Redis containers.

## Deployment Architecture

For a simple AWS demo, FHIRBridge can run on one EC2 instance with Docker Compose:

```text
EC2 instance
  -> backend container
  -> PostgreSQL container
  -> Redis container
  -> PostgreSQL Docker volume
```

Expose only the backend port publicly:

```text
8080
```

Keep these internal:

```text
5432 PostgreSQL
6379 Redis
```

Typical EC2 setup:

```bash
sudo apt update
sudo apt install docker.io docker-compose-plugin git -y
sudo systemctl enable docker
sudo systemctl start docker
sudo usermod -aG docker ubuntu
```

Project startup on EC2:

```bash
git clone https://github.com/Harsha41-dev/FHIRBridge-Healthcare-Interoperability-API.git
cd FHIRBridge-Healthcare-Interoperability-API
cp .env.example .env
nano .env
docker compose up -d --build
docker compose logs -f backend
```

Main AWS `.env` values:

```text
POSTGRES_DB=fhirbridge
POSTGRES_USER=fhirbridge
POSTGRES_PASSWORD=<strong-db-password>
SPRING_PROFILES_ACTIVE=prod
JWT_SECRET=<long-random-secret>
JWT_EXPIRATION_MS=3600000
DEMO_DATA_ENABLED=true
DEMO_VISITOR_EMAIL=visitor@fhirbridge.demo
DEMO_VISITOR_PASSWORD=<visitor-demo-password>
CACHE_TTL_MINUTES=10
RATE_LIMIT_ENABLED=true
RATE_LIMIT_REQUESTS_PER_MINUTE=100
SERVER_PORT=8080
```

Private admin bootstrap variables:

```text
BOOTSTRAP_ADMIN_EMAIL=<private-admin-email>
BOOTSTRAP_ADMIN_PASSWORD=<private-admin-password>
```

These values are configured during deployment and are not displayed in Swagger or stored in the repository.

For a more production-like AWS setup, the services could be split later:

| Component | AWS service |
| --- | --- |
| Application | EC2 or ECS |
| Database | Amazon RDS PostgreSQL |
| Redis | Amazon ElastiCache |
| Secrets | AWS Secrets Manager |
| Monitoring | Amazon CloudWatch |
| HTTPS routing | Application Load Balancer and ACM |

FHIRBridge focuses on the application and container setup. AWS resources are created manually; Terraform and Kubernetes are outside the current project scope.

## Testing

Run all tests:

```bash
mvn test
```

Run full Maven verification:

```bash
mvn verify
```

Implemented test areas:

- authentication and JWT behavior
- role-based authorization
- patient-level authorization
- Patient and Practitioner APIs
- Appointment conflict behavior
- Encounter workflow
- Observation, Condition, and MedicationRequest APIs
- FHIR Bundle search responses
- OperationOutcome error responses
- Redis cache behavior through Spring Cache abstraction
- rate limiting
- idempotency
- audit logging
- mapper behavior
- Swagger/OpenAPI availability

H2 is used for lightweight automated tests. PostgreSQL-specific behavior, such as the appointment partial unique index, is best verified with Docker/PostgreSQL during deployment.

## Project Verification

Project checks:

```bash
mvn test
mvn -DskipTests package
docker compose up -d --build
docker compose ps
docker compose logs backend
```

Smoke-test endpoints:

```text
GET /health
GET /swagger-ui/index.html
GET /v3/api-docs
POST /api/auth/login
GET /fhir/Patient?name=Aarav&page=0&size=20
GET /fhir/Observation?patient={patientId}&page=0&size=20
GET /api/admin/audit-logs?page=0&size=20
```

Verify PostgreSQL migrations:

```bash
docker compose exec postgres psql -U fhirbridge -d fhirbridge -c "SELECT installed_rank, version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
```

Verify appointment indexes:

```bash
docker compose exec postgres psql -U fhirbridge -d fhirbridge -c "SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'appointments';"
```

Verify Redis:

```bash
docker compose exec redis redis-cli ping
```

Expected Redis response:

```text
PONG
```

## Configuration And Secrets

Runtime secrets are supplied through environment variables. The repository includes `.env.example` with placeholder values so the required configuration is visible without storing real passwords or keys.

In a deployed demo, the visitor account is an `INTEGRATION_CLIENT` with read/search access to fake data. Deployment passwords, JWT secrets, database credentials, and AWS keys stay outside the source code.

## Limitations

- Simplified FHIR R4-style subset only
- Not a certified FHIR server
- Not a production clinical system
- No full FHIR search engine
- No CapabilityStatement
- No resource history or versioning
- No terminology server or clinical code validation
- No OAuth2/OIDC flow
- No refresh tokens
- No public self-registration
- No general update/delete endpoints
- Redis caches only Patient and Practitioner by-ID lookups
- Rate limiting is in-memory per backend instance
- Idempotency does not compare request-body hashes
- Idempotency keys do not expire automatically
- Audit logging stores successful metadata-only events, not failed security events
- H2 tests do not prove every PostgreSQL-specific behavior

## Future Improvements

- Add request fingerprinting for idempotency mismatch detection
- Add scheduled cleanup for old idempotency keys
- Add Redis-backed distributed rate limiting
- Add PostgreSQL/Testcontainers integration tests
- Add richer terminology validation for clinical codes
- Add OAuth2/OIDC for integration clients
- Add update/deactivate workflows where clinically appropriate
- Add HTTPS and domain setup for the deployed API
- Add monitoring dashboards with CloudWatch
- Add more FHIR metadata where it improves learning value

## What I Learned

Working on FHIRBridge helped me understand that healthcare APIs need more than CRUD endpoints. A backend that exposes patient data must separate database entities from API DTOs, validate inputs, enforce roles, and also check whether the logged-in user can access a specific patient's records.

The project also demonstrates why Flyway is useful for database schema control, how Redis caching can improve repeated ID lookups without replacing authorization, why idempotency matters for external systems retrying POST requests, and why audit logs should record metadata without storing sensitive clinical payloads.

Overall, FHIRBridge shows practical Java backend engineering while staying simple enough to explain clearly in an interview.
