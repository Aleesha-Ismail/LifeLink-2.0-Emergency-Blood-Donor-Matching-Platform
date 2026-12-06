# LifeLink 2.0 — Technical Write-up

## 1. Problem

Every year, patients in emergency and surgical care die or suffer complications
because compatible blood is not located and delivered in time. The core problems
are:

- **Fragmented donor information.** Donor blood types and availability are
  scattered across phone calls, spreadsheets, and informal networks.
- **Slow matching.** Manually cross-referencing blood-type compatibility and
  geographic proximity is error-prone and slow.
- **No accountability.** There is no reliable record of who requested, who
  proposed, and who fulfilled a match — a serious gap for medical governance.

LifeLink 2.0 is an emergency blood donor matching platform that connects
hospitals with compatible, nearby donors in real time, and records every
significant action in an immutable audit trail.

## 2. Design

### Architecture
A layered Spring Boot 3 (Java 17) monolith:

```
Controller  ->  Service  ->  Repository (Spring Data JPA)  ->  PostgreSQL
```

- **Controllers** (`/api/auth`, `/api/donors`, `/api/requests`, `/api/matches`,
  `/api/admin`) expose a REST API documented with springdoc/Swagger UI.
- **Services** hold business logic: `AuthService`, `DonorService`,
  `RequestService`, `MatchingService`, `NotificationService`, `AuditService`.
- **Repositories** are Spring Data JPA interfaces.
- **Schema** is managed by Flyway (`V1__init.sql`); Hibernate runs with
  `ddl-auto: validate` so the schema is the single source of truth.

### Security
- Stateless JWT authentication. `AuthService` issues tokens on
  register/login; `JwtAuthFilter` validates the `Authorization: Bearer` header
  on each request.
- Role-based access control via `@PreAuthorize` and URL matchers in
  `SecurityConfig` (`DONOR`, `HOSPITAL`, `ADMIN`).
- Passwords hashed with BCrypt.

### Matching engine
`MatchingService` computes compatibility using a blood-type compatibility map
(e.g. O-negative is a universal donor; AB-positive is a universal recipient),
then ranks candidate donors by **Haversine distance** from the request location,
filtering by a configurable radius. Donors are sorted nearest-first.

### Audit logging
`AuditService` writes `AuditLog` rows (actor, action, entity type/id, timestamp)
for the key flows: **register**, **login**, **create/cancel request**, and
**propose match**. Writes run in a `REQUIRES_NEW` transaction and swallow
failures so auditing can never break a primary operation. Admins read the trail
via `GET /api/admin/audit-logs`.

### Internationalisation
`LocaleConfig` installs an `AcceptHeaderLocaleResolver` defaulting to English and
supporting `en` and `ur` (Urdu). Message bundles live in
`messages.properties` / `messages_ur.properties` and are served through the
Spring `MessageSource`.

### Real-time notifications
A STOMP-over-WebSocket endpoint (`/ws`) broadcasts new blood requests to
subscribers on `/topic/requests` via `NotificationService`.

### Frontend
A deliberately minimal, build-step-free static frontend under
`src/main/resources/static` (`index`, `login`, `donor`, `request`, `admin`
pages plus `app.js` and `styles.css`). It talks to the REST API with `fetch`,
stores the JWT in `localStorage`, and renders forms and tables.

## 3. Challenges

- **Correctness of compatibility rules.** Blood transfusion compatibility is
  subtle (Rh factor, plasma vs. red cells). We encoded the widely accepted
  red-cell compatibility matrix and covered it with unit tests.
- **Distance accuracy.** We used the Haversine formula rather than a flat
  approximation so results are correct across cities and regions.
- **Audit durability.** A naive audit write inside the business transaction
  would be lost on rollback. Using `REQUIRES_NEW` plus a guarded try/catch keeps
  the trail reliable without coupling it to business outcomes.
- **Security vs. usability.** The static frontend and Swagger must be reachable
  without a token, while the API stays locked down; `SecurityConfig` carefully
  whitelists only those public paths.
- **Schema stability.** `validate` mode means the Flyway migration must exactly
  match the JPA mappings; enum columns are stored as `VARCHAR` by convention.

## 4. Impact

- **Faster matching:** compatible donors are ranked by proximity in one call,
  cutting the manual cross-referencing step.
- **Transparency & governance:** a complete audit trail supports medical
  accountability and incident review.
- **Accessibility:** Urdu localisation and a no-build web UI lower the barrier
  to adoption for non-technical hospital staff.
- **Deployability:** Docker, Render, and Fly.io configurations make the service
  reproducible from laptop to cloud.

## 5. Learnings

- Transaction propagation semantics (`REQUIRES_NEW`) are essential for
  side-channel concerns such as auditing.
- Keeping the schema authoritative (Flyway + `validate`) prevents drift between
  entities and the database.
- A build-step-free frontend is a pragmatic choice for demos and internal tools,
  trading some polish for zero tooling overhead.
- Security configuration is a whitelist exercise: every newly added public
  asset must be explicitly permitted.
- Clear service boundaries (matching, notification, audit) keep the codebase
  testable in isolation with Mockito.