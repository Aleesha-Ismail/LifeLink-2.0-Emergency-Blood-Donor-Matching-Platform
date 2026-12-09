# Security Policy

## Supported versions

LifeLink 2.0 is under active development. Security fixes are applied to the
latest commit on `main`.

## Reporting a vulnerability

Please **do not open a public issue** for security problems.

- Use GitHub's [private vulnerability reporting](https://github.com/Aleesha-Ismail/LifeLink-2.0-Emergency-Blood-Donor-Matching-Platform/security/advisories/new)
  (Security → Advisories → Report a vulnerability), or
- email the maintainer at `aleeshaismail1@gmail.com`.

Include a description, reproduction steps, affected endpoint/version, and any
suggested fix. You can expect an initial response within 72 hours. Please allow
time for a fix before public disclosure.

## Scope

In scope:

- Authentication and authorization flaws (JWT handling, refresh-token rotation, RBAC)
- Injection, broken access control, SSRF
- Exposure of donor or patient data
- Rate-limit bypass and denial-of-service vectors
- Secrets committed to the repository

Out of scope:

- Findings that require a compromised device or browser extension
- Volumetric attacks against a deployment without prior coordination
- The demo accounts and demo JWT fallback that exist only in local/dev profiles

## Secure deployment checklist

- Set `SPRING_PROFILES_ACTIVE=prod`.
- Provide `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and
  `CORS_ALLOWED_ORIGINS` through the environment; never commit them.
- Generate `JWT_SECRET` as at least 256 bits of random data, Base64-encoded, e.g.
  `openssl rand -base64 48`.
- Terminate TLS at the proxy and forward `X-Forwarded-*` headers.
- Rotate the database password and JWT secret if either is ever exposed.
- Keep dependencies patched (`mvn dependency-check`, Dependabot).
