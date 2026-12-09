# LifeLink 2.0 — Emergency Blood Donor Matching Platform

[![CI](https://github.com/Aleesha-Ismail/LifeLink-2.0-Emergency-Blood-Donor-Matching-Platform/actions/workflows/ci.yml/badge.svg)](https://github.com/Aleesha-Ismail/LifeLink-2.0-Emergency-Blood-Donor-Matching-Platform/actions/workflows/ci.yml)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

LifeLink connects hospitals with compatible, nearby blood donors in real time.
Hospitals publish emergency blood requests; the matching engine ranks available
donors by blood-type compatibility and distance; donors accept matches; every
significant action lands in an immutable audit log.

## Tech stack

| Layer | Technology |
| --- | --- |
| Runtime | Java 21 (LTS), Spring Boot 3.5 |
| Web | Spring MVC, Spring WebSocket (STOMP), Server-Sent Events |
| Persistence | Spring Data JPA, PostgreSQL 16+, Flyway migrations |
| Security | Spring Security, JWT access tokens (jjwt 0.13), rotating hashed refresh tokens, role-based access (DONOR / HOSPITAL / ADMIN), rate limiting |
| API docs | springdoc OpenAPI / Swagger UI |
| Observability | Spring Boot Actuator, Micrometer, Prometheus registry, JaCoCo |
| Frontend | Static HTML/CSS/JS (no build step), bilingual EN / UR with RTL support |
| Testing | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers |
| Packaging | Docker (multi-stage), docker-compose, Render, Fly.io |

## Project layout

```
src/main/java/com/lifelink
  LifeLinkApplication.java
  audit/            @Auditable annotation + audit aspect
  config/           AppProperties, SecurityConfig, WebSocketConfig, LocaleConfig, OpenApiConfig, DataSeeder (dev)
  security/         JwtUtil, JwtAuthFilter, RateLimitFilter, REST entry point / denied handler
  controller/       Auth, Donor, Request, Match, Inventory, Admin, Events (SSE), I18n
  exception/        ApiException hierarchy + GlobalExceptionHandler (RFC 7807 ProblemDetail)
  model/            User, Role, BloodType, Donor, BloodRequest, Match, AuditLog, RefreshToken, PasswordResetToken, BloodInventory
  repository/       Spring Data JPA repositories
  service/          Auth, RefreshToken, PasswordReset, Donor, Request, Matching, Match, Inventory, Analytics, Notification, Mail, Audit, I18n, BloodCompatibility
  dto/              Request/response records
src/main/resources
  application.yml / application-dev.yml / application-prod.yml
  db/migration/     V1__init.sql, V2__upgrade.sql
  messages.properties, messages_ur.properties
  static/           index.html, login.html, donor.html, request.html, admin.html, app.js, styles.css
src/test/java/com/lifelink
  ... unit tests
  LifeLinkApiIT.java  (Testcontainers end-to-end, tagged "integration")
```

## Prerequisites

- Java 21 (Temurin recommended)
- Maven 3.9+ (or the included `mvnw`)
- PostgreSQL 16/17 (or Docker)

## Local run

### With Docker Compose (recommended)

```bash
docker compose up --build
```

This starts PostgreSQL, MailHog (SMTP at 1025, UI at http://localhost:8025)
and the app with the `dev` profile (seeded demo data) on
http://localhost:8080.

### Without Docker

1. Create a PostgreSQL database `lifelink` with user `lifelink` / password `lifelink`.
2. Export environment variables (see `.env.example`) or rely on the defaults:
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/lifelink
   export DB_USERNAME=lifelink
   export DB_PASSWORD=lifelink
   export JWT_SECRET=<base64-encoded-hs256-secret>
   ```
3. Run:
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   # or
   mvn spring-boot:run
   ```

Flyway runs automatically on startup (`ddl-auto: validate`).

## Demo credentials (dev profile)

Seeded by `DataSeeder` when `SPRING_PROFILES_ACTIVE=dev`:

| Role | Email | Password |
| --- | --- | --- |
| ADMIN | admin@lifelink.test | Password123! |
| HOSPITAL | hospital@lifelink.test | Password123! |
| DONOR | donor@lifelink.test | Password123! |
| DONOR | donor2@lifelink.test | Password123! |

Public registration always creates DONOR accounts.

## API overview

Base path: `/api`. JWT: `Authorization: Bearer <access token>`.

| Method | Endpoint | Roles | Description |
| --- | --- | --- | --- |
| POST | `/auth/register` | all | Register (DONOR) + token pair |
| POST | `/auth/login` | all | Login + token pair |
| POST | `/auth/refresh` | all | Rotate refresh token, new pair |
| POST | `/auth/logout` | all | Revoke refresh token |
| POST | `/auth/password-reset` | all | Request reset token |
| POST | `/auth/password-reset/confirm` | all | Set new password |
| GET | `/donors?bloodType=&page=&size=` | DONOR/HOSPITAL/ADMIN | Paged available donors |
| POST | `/donors` | DONOR | Create/update own donor profile |
| GET | `/donors/me` | DONOR | Own donor profile |
| PATCH | `/donors/me/availability?available=` | DONOR | Toggle availability |
| GET | `/requests?status=&urgency=&bloodType=` | DONOR/HOSPITAL/ADMIN | Paged requests |
| POST | `/requests` | HOSPITAL/ADMIN | Create request |
| GET | `/requests/{id}` | DONOR/HOSPITAL/ADMIN | Get request |
| DELETE | `/requests/{id}` | HOSPITAL/ADMIN | Cancel (requester/admin) |
| POST | `/requests/{id}/fulfill` | HOSPITAL/ADMIN | Mark fulfilled |
| GET | `/matches/requests/{id}/candidates?radiusKm=` | DONOR/HOSPITAL/ADMIN | Ranked compatible donors |
| POST | `/matches` | HOSPITAL/ADMIN | Propose match |
| GET | `/matches/{id}` | DONOR/HOSPITAL/ADMIN | Get match |
| GET | `/matches/mine` | DONOR/HOSPITAL/ADMIN | Matches where I am the donor |
| GET | `/matches/request/{id}` | HOSPITAL/ADMIN | Matches for a request |
| POST | `/matches/{id}/accept` | DONOR/ADMIN | Accept |
| POST | `/matches/{id}/decline` | DONOR/HOSPITAL/ADMIN | Decline |
| POST | `/matches/{id}/complete` | HOSPITAL/ADMIN | Complete after donation |
| POST | `/matches/{id}/cancel` | DONOR/HOSPITAL/ADMIN | Cancel |
| GET | `/inventory` | HOSPITAL/ADMIN | Own inventory |
| GET | `/inventory/totals` | DONOR/HOSPITAL/ADMIN | Units per blood type |
| PUT | `/inventory` | HOSPITAL/ADMIN | Set units |
| GET | `/admin/users` | ADMIN | Paged users |
| GET | `/admin/audit-logs` | ADMIN | Paged audit log |
| GET | `/admin/analytics` | ADMIN | Platform analytics |
| GET | `/admin/ping` | ADMIN | Health check |
| GET | `/events` | authenticated | SSE stream (accepts `access_token` query param) |
| GET | `/i18n/messages?lang=en\|ur` | all | UI message bundle |

Errors use RFC 7807 `application/problem+json`.

OpenAPI docs: http://localhost:8080/v3/api-docs · Swagger UI: http://localhost:8080/swagger-ui.html

## WebSocket

- STOMP endpoint: `/ws` (JWT required in the `Authorization` header of the CONNECT frame)
- Topics: `/topic/requests`, `/topic/matches`, user queue `/user/queue/match-updates`

## Tests

```bash
mvn test                  # unit + controller tests (no Docker needed)
mvn verify -Pintegration  # adds Testcontainers integration tests (Docker required)
```

The `integration` profile binds the Maven Failsafe plugin to `integration-test` /
`verify`, so `LifeLinkApiIT` is only executed when you ask for it. The test is
tagged `@Tag("integration")` and is skipped automatically when Docker is not
available.

## CI

`.github/workflows/ci.yml` builds on Java 21 with a PostgreSQL 17 service and
runs `mvn -B verify -Pintegration` on every push/PR, uploading both Surefire and
Failsafe reports.

## Security

See [`SECURITY.md`](SECURITY.md) for the disclosure process and deployment
checklist. The base configuration has **no default JWT secret**; set
`JWT_SECRET` in every environment. The `dev` profile provides a local-only
fallback so `mvn spring-boot:run -Dspring-boot.run.profiles=dev` works out of
the box.

## Deployment

- Docker image: `docker build -t lifelink .`
- Render: `render.yaml` blueprint
- Fly.io: `fly.toml` (`fly deploy`)

Production requires at least `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` and `CORS_ALLOWED_ORIGINS`.

## License

Apache License 2.0 — see [`LICENSE`](LICENSE).
