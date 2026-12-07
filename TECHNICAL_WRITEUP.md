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
A layered Spring Boot 3.5 (Java 21) monolith:

```
Controller  ->  Service  ->  Repository (Spring Data JPA)  ->  PostgreSQL
                   |
                   +--> Notification (WebSocket / SSE / Mail)
                   +--> Audit (@Auditable AOP -> REQUIRES_NEW)
```

- **Controllers** (`/api/auth`, `/api/donors`, `/api/requests`, `/api/matches`,
  `/api/inventory`, `/api/admin`, `/api/events`, `/api/i18n`) expose a REST API
  documented with springdoc/Swagger UI. List endpoints are paginated and
  sortable (`Page<T>`, serialized through the stable `VIA_DTO` shape).
- **Services** hold business logic, one per concern: `AuthService`,
  `RefreshTokenService`, `PasswordResetService`, `DonorService`,
  `RequestService`, `MatchingService`, `MatchService`, `InventoryService`,
  `AnalyticsService`, `NotificationService`, `MailNotifier`, `AuditService`,
  `I18nService` and the pure `BloodCompatibility` rules.
- **Repositories** are Spring Data JPA interfaces with derived queries and
  targeted JPQL (bounding-box donor search, filtered request search).
- **Schema** is managed by Flyway (`V1__init.sql`, `V2__upgrade.sql`); Hibernate
  runs with `ddl-auto: validate` so the schema is the single source of truth.

### Security
- **Short-lived access tokens** (JWT, HS256, 15 min default) plus **opaque
  refresh tokens** (7 days) that are rotated on every use. Only SHA-256 hashes
  of refresh tokens are stored; replay of a rotated token revokes the whole
  token family for that user.
- **Rate limiting** on `/api/auth/**` (in-memory fixed window, configurable;
  swap the store for Redis in a multi-instance deployment).
- Role-based access control via `@PreAuthorize` and URL matchers in
  `SecurityConfig` (`DONOR`, `HOSPITAL`, `ADMIN`), with stateless sessions,
  explicit CORS, HSTS and security headers.
- 401/403 responses are RFC 7807 `ProblemDetail` JSON instead of redirects.
- Passwords hashed with BCrypt (strength 12); password reset uses single-use,
  hashed, 30-minute tokens and revokes all sessions afterward.
- WebSocket STOMP `CONNECT` frames are authenticated with the same JWT.

### Matching engine
`MatchingService` resolves the compatible donor types for the requested blood
type via `BloodCompatibility` (O-negative universal donor, AB-positive
universal recipient), then:

1. computes a **bounding box** around the request location and queries only
   donors inside it (indexed on `(blood_type, available)` and
   `(latitude, longitude)`),
2. computes exact **Haversine** distances for the candidates,
3. filters by radius (clamped to a configurable maximum) and sorts
   nearest-first.

This avoids loading the whole donor table into memory. Proposing a match
validates compatibility, donor eligibility (90-day cooldown), duplicate active
matches, and self-matching, then persists a `Match` and notifies the donor.

### Match lifecycle
`MatchService` enforces a state machine:

```
PROPOSED -> ACCEPTED -> COMPLETED
   |  \        |
   v   \       v
DECLINED      CANCELLED
```

Every transition is validated; completing a donation stamps the donor's
`lastDonated`, takes them off availability, and auto-fulfils the request once
the requested number of units is completed.

### Audit logging
`@Auditable` on service methods plus `AuditAspect` writes `AuditLog` rows
(actor, action, entity type/id, timestamp) after successful execution. The
entity id is resolved from the returned `Identifiable` DTO, a `Long` return, or
the first `Long` argument. Writes run in a `REQUIRES_NEW` transaction and
swallow failures so auditing can never break a primary operation. Admins read
the trail via `GET /api/admin/audit-logs`.

### Internationalisation
`LocaleConfig` installs an `AcceptHeaderLocaleResolver` defaulting to English
and supporting `en` and `ur` (Urdu). Message bundles live in
`messages.properties` / `messages_ur.properties`; the frontend fetches them from
`GET /api/i18n/messages?lang=ur` and switches to RTL layout for Urdu.

### Real-time notifications
`NotificationService` fans out to:

- STOMP topics over WebSocket (`/topic/requests`, `/topic/matches`,
  `/user/queue/match-updates`),
- **Server-Sent Events** (`/api/events`) for the bundled frontend,
- email for direct match proposals (MailHog in development).

### Frontend
A deliberately minimal, build-step-free static frontend under
`src/main/resources/static` (`index`, `login`, `donor`, `request`, `admin`
pages plus `app.js` and `styles.css`). It talks to the REST API with `fetch`,
keeps the access token in `localStorage`, transparently refreshes it on 401,
renders with escaped templates, shows toast notifications, subscribes to SSE,
and supports English/Urdu with RTL layout.

## 3. Challenges

- **Correctness of compatibility rules.** Blood transfusion compatibility is
  subtle (Rh factor, plasma vs. red cells). We encoded the widely accepted
  red-cell compatibility matrix and covered every recipient type with unit
  tests.
- **Distance accuracy at scale.** A full donor scan is fine for a demo but not
  for a growing dataset. The bounding-box pre-filter in SQL plus exact
  Haversine in memory keeps correctness while cutting the candidate set by
  orders of magnitude.
- **Token security.** Long-lived JWTs are a liability. Splitting into a
  short-lived access token and a rotating, hashed refresh token (with reuse
  detection) gives revocation and theft detection without server-side session
  lookups on every request.
- **Audit durability.** A naive audit write inside the business transaction
  would be lost on rollback. `REQUIRES_NEW` plus a guarded try/catch keeps the
  trail reliable without coupling it to business outcomes.
- **Schema stability.** `validate` mode means every migration must exactly
  match the JPA mappings; enum columns are stored as `VARCHAR` by convention.
- **Consistent error contracts.** Centralizing exception mapping in
  `GlobalExceptionHandler` removed ad-hoc error shapes and guarantees no stack
  traces leak to clients.
- **Zero-build frontend vs. usability.** The pages are static, so all rendering
  and escaping is explicit JavaScript; the shared helpers (`escapeHtml`,
  `badge`, `api`) keep it maintainable and XSS-safe.

## 4. Impact

- **Faster matching:** compatible donors are ranked by proximity in one call,
  cutting the manual cross-referencing step.
- **Transparency & governance:** a complete audit trail supports medical
  accountability and incident review.
- **Closed loop:** request → candidate ranking → proposal → acceptance →
  completion is stateful and verifiable, not just a notification.
- **Accessibility:** Urdu localisation (with RTL) and a no-build web UI lower
  the barrier to adoption for non-technical hospital staff.
- **Operability:** Actuator health probes, Prometheus metrics, structured
  configuration validation, Docker/Render/Fly.io configs and CI make the
  service reproducible from laptop to cloud.

## 5. Learnings

- Transaction propagation semantics (`REQUIRES_NEW`) are essential for
  side-channel concerns such as auditing.
- Keeping the schema authoritative (Flyway + `validate`) prevents drift between
  entities and the database.
- Pagination and DTO records keep the API stable while the domain evolves.
- Security configuration is a whitelist exercise: every newly added public
  asset must be explicitly permitted.
- Clear service boundaries (matching, lifecycle, notification, audit) keep the
  codebase testable in isolation with Mockito, and a Docker-less unit suite
  keeps the feedback loop fast.
