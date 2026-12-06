# LifeLink 2.0 — Emergency Blood Donor Matching Platform

Spring Boot 3.2 (Java 17) Maven project skeleton.

## Tech stack

- Spring Boot 3.2.0, Java 17
- Spring Web, Spring Data JPA, Spring Security, WebSocket (STOMP), Validation, Flyway
- PostgreSQL (runtime), Testcontainers (tests)
- JWT (jjwt 0.12.3), Lombok, springdoc OpenAPI / Swagger UI

## Project layout

```
src/main/java/com/lifelink
  LifeLinkApplication.java
  config/          SecurityConfig, WebSocketConfig
  security/        JwtUtil, JwtAuthFilter
  controller/      Auth, Donor, Request, Match, Admin controllers
  model/           User, Role, BloodType, Donor, BloodRequest, Match, AuditLog
  repository/      JpaRepository for each entity
  service/         AuthService, DonorService, RequestService, MatchingService, NotificationService
  dto/             request/response DTOs
src/main/resources
  application.yml
  db/migration/V1__init.sql
src/test/java/com/lifelink/service/MatchingServiceTest.java
```

## Prerequisites

- Java 17 (Temurin recommended)
- Maven 3.9+
- PostgreSQL 16 (or Docker)

## Local run

### With Docker Compose (recommended)

```bash
docker compose up --build
```

The app starts on http://localhost:8080 and connects to the `postgres` service on port 5432.

### Without Docker

1. Create a PostgreSQL database `lifelink` with user `lifelink` / password `lifelink`.
2. Export the datasource env vars (defaults match the above):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/lifelink
export DB_USERNAME=lifelink
export DB_PASSWORD=lifelink
export JWT_SECRET=<base64-encoded-hs256-secret>
export JWT_EXPIRATION_MS=86400000
```

3. Run:

```bash
./mvnw spring-boot:run
# or
mvn spring-boot:run
```

Flyway runs automatically on startup (`ddl-auto: validate`).

## Demo credentials

Register a new user via `POST /api/auth/register` (defaults to `DONOR` role).
Register a second user with `HOSPITAL`/`ADMIN` role manually in the `users` table
(`role` column is VARCHAR) or seed it via Flyway.

Example seed user:

```sql
INSERT INTO users (email, password, role, created_at)
VALUES ('admin@lifelink.test', '$2a$10$...', 'ADMIN', now());
```

Passwords are stored BCrypt-encoded.

## API overview

Base path: `/api`

| Method | Endpoint | Roles | Description |
|--------|----------|-------|-------------|
| POST | `/api/auth/register` | all | Register user (DONOR) + JWT |
| POST | `/api/auth/login` | all | Login + JWT |
| GET | `/api/donors` | DONOR/HOSPITAL/ADMIN | List available donors |
| POST | `/api/donors` | DONOR | Create donor profile |
| GET | `/api/donors/{id}` | DONOR/HOSPITAL/ADMIN | Get donor |
| GET | `/api/requests` | DONOR/HOSPITAL/ADMIN | List blood requests |
| POST | `/api/requests` | HOSPITAL/ADMIN | Create blood request |
| GET | `/api/requests/{id}` | DONOR/HOSPITAL/ADMIN | Get request |
| DELETE | `/api/requests/{id}` | HOSPITAL/ADMIN | Cancel request |
| GET | `/api/matches/requests/{id}?radiusKm=50` | DONOR/HOSPITAL/ADMIN | Ranked compatible donors |
| POST | `/api/matches` | HOSPITAL/ADMIN | Propose a match |
| GET | `/api/admin/users` | ADMIN | List users |
| GET | `/api/admin/audit-logs` | ADMIN | Audit logs |
| GET | `/api/admin/ping` | ADMIN | Health check |

JWT: send `Authorization: Bearer <token>`.

OpenAPI docs: http://localhost:8080/v3/api-docs  
Swagger UI: http://localhost:8080/swagger-ui.html

## WebSocket

STOMP endpoint: `/ws`  
Broadcast topic: `/topic/requests` (new blood requests)

## Running tests

```bash
mvn test
```

`MatchingServiceTest` covers blood-type compatibility and Haversine distance ranking.
Testcontainers Postgres is available for integration tests.

## CI

`.github/workflows/ci.yml` builds and verifies on every push/PR with a PostgreSQL 16 service container.