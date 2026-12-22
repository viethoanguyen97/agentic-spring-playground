# 0005. Version the spring-data schema with Flyway and test it on PostgreSQL

- Status: Accepted
- Date: 2026-12-22
- Issue: #89

## Context
All persistence in the repository runs on in-memory H2 and no schema is versioned: `spring-testing` lets Hibernate
create the tables, and `spring-batch` uses `spring.jpa.hibernate.ddl-auto=update`. A real service owns its schema:
the schema is created by versioned migrations, reviewed like code, and the mapping is checked against it. The
`spring-data` module is an empty placeholder (only a `pom.xml`). Versions come from the Spring Boot BOM; the root POM
must not change. CI runs integration tests on the runner's Docker with Testcontainers.

## Decision
- `spring-data` becomes an application module (`SpringDataApplication`, package `com.hovispace.javacommons.springdata`)
  with a small order domain: `Customer` 1 to n `PurchaseOrder`.
- The schema is created by **Flyway** from SQL migrations in `spring-data/src/main/resources/db/migration`
  (`V1__create_customer_and_purchase_order.sql`). Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`, so a
  mapping that does not match the schema stops the application at startup.
- The database is **PostgreSQL**. Integration tests run against PostgreSQL in Testcontainers (one shared container with
  a pinned image tag), never H2, so the migrations that ship are the ones that are tested.
- Dependencies, all versioned by the Spring Boot BOM: `org.springframework.boot:spring-boot-starter-data-jpa`,
  `org.springframework.boot:spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql`,
  `org.postgresql:postgresql` (runtime); test scope: `spring-boot-starter-test`, `spring-boot-starter-data-jpa-test`,
  `spring-boot-starter-flyway-test`, `org.testcontainers:testcontainers-postgresql`,
  `org.testcontainers:testcontainers-junit-jupiter`.
- Other modules stay on H2. Moving them is a separate decision.

## Alternatives considered
- Liquibase — also in the Boot BOM; its XML/YAML changelogs abstract over SQL, which this example does not need. Plain
  SQL migrations are easier to read and review, and Flyway needs no extra format.
- `ddl-auto=create`/`update` — no history, no review of schema changes, and `update` never drops or renames; the schema
  drifts from what was tested.
- H2 in PostgreSQL mode for tests — fast, but it is not PostgreSQL (`timestamptz`, identity columns, constraint
  names and index behaviour differ), so tests could pass against a schema production rejects.

## Consequences
- The schema is reviewable and repeatable; an entity change without a migration fails at startup and in tests.
- Every schema change needs a new `V<n>__*.sql`; an applied migration is never edited (Flyway checksums fail).
- `spring-data` integration tests need Docker (CI has it); the first run pulls the PostgreSQL image.
- Running the jar by hand needs a PostgreSQL server; a Compose file is #94's work.
- Flyway's PostgreSQL support is a separate artifact (`flyway-database-postgresql`); forgetting it fails at startup
  with "Unsupported Database".
