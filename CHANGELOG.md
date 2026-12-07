# Changelog

All notable changes to LifeLink are documented here.
Format based on [Keep a Changelog](https://keepachangelog.com/).

## [2.0.0] - 2026-12-07

### Upgraded
- Spring Boot 3.2.0 -> 3.5.16, Java 17 -> 21 (LTS), jjwt 0.12.3 -> 0.13.0,
  springdoc 2.3.0 -> 2.8.17, Testcontainers managed by the Spring Boot BOM.
- Replaced the non-existent `spring-boot-starter-flyway` with
  `flyway-core` + `flyway-database-postgresql`; project now builds.
- Added the missing Maven wrapper, JaCoCo, Maven Enforcer, Actuator and
  Prometheus metrics.

### Added
- Refresh tokens (hashed, rotated, reuse detection) and password reset flow.
- Rate limiting on authentication endpoints.
- RFC 7807 problem details for every error, with field-level validation errors.
- Match lifecycle state machine (PROPOSED / ACCEPTED / DECLINED / COMPLETED /
  CANCELLED) with authorization and automatic request fulfilment.
- Donor eligibility cooldown, hospital blood inventory and admin analytics.
- Server-Sent Events stream and authenticated STOMP WebSocket.
- Bounding-box + Haversine matching with pagination.
- Bilingual UI (English/Urdu, RTL) backed by `/api/i18n/messages`.
- Polished static frontend with the previously missing `styles.css`,
  token refresh, toasts, modals and match flows.
- `V2__upgrade.sql` Flyway migration (token stores, inventory, indexes).
- Dev data seeder, CI workflow, `.env.example`, Docker Compose with MailHog,
  multi-stage non-root Dockerfile, updated Render/Fly.io configs.
- Integration test suite with Testcontainers.

### Changed
- DTOs are Java records; services use constructor injection.
- Admin endpoints no longer expose `User` entities (password hashes) directly.
- Audit logging is annotation-driven (`@Auditable` + aspect).
- `/api/matches/requests/{id}` became `/api/matches/requests/{id}/candidates`;
  request cancellation returns the updated request instead of a message.
- Access tokens now expire in 15 minutes by default (refresh tokens cover the
  session); configure with `JWT_ACCESS_EXPIRATION_MS`.

### Fixed
- Broken Maven build (missing starter version).
- Email uniqueness check was case-sensitive on registration.
- Missing `styles.css` referenced by every page.
- Static assets and `/error` are correctly whitelisted.
