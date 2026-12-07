# Contributing to LifeLink

Thanks for your interest! Here is how to contribute.

## Getting started

1. Fork and clone the repository.
2. Install Java 21 and Maven 3.9+ (or use the included `./mvnw`).
3. Start PostgreSQL (or `docker compose up postgres`) and run
   `mvn spring-boot:run -Dspring-boot.run.profiles=dev`.

## Development workflow

- Create a feature branch: `git checkout -b feat/my-change`.
- Keep the build green: `mvn test` must pass before you push.
- Integration tests (`mvn verify`) need Docker and run in CI.
- Match the existing style: constructor injection, records for DTOs,
  Flyway migrations for every schema change (`V{n}__description.sql`),
  RFC 7807 errors through `GlobalExceptionHandler`.

## Adding a database change

1. Add a new `src/main/resources/db/migration/V{n}__*.sql` (never edit an
   applied migration).
2. Update the matching JPA entity.
3. Run the app so Hibernate validates the schema (`ddl-auto: validate`).

## Pull requests

- Describe the problem and the solution.
- Include tests for new behaviour.
- Link related issues.
