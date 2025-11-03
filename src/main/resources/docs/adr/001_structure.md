# ADR-001: Architecture, YAML configuration, build & “blueprints”

**Status**: Accepted  
**Date**: 13.10.25  
**Owner**: axionode

---

## 1) Context

We are building a **Car Database REST service**. The input is a CSV with columns like `Make`, `Model`, `Year`, `Category`. The service must expose read endpoints and support repeatable imports without creating duplicates.

This ADR documents:

- the chosen **data model shape** (simplified “model-per-year” row),
- the **YAML configuration** we rely on,
- how the **application is assembled and run**,
- which **diagrams (“blueprints”)** we keep and where,
- and key **trade-offs**.

---

## 2) Decision

### 2.1 Data model (simplified)

We use one table per **model-year** row (no separate `Model` table).  
Uniqueness = `(make_id, model_name, year)`.  
This eliminates an extra join for typical queries.

Core tables:

- `manufacturer(id, name unique-ci)`  
- `model_year(id, make_id → manufacturer.id, model_name, year, unique(make_id, model_name, year))`  
- `body_style(id, name unique-ci)`  
- `model_year_body_style(model_year_id, body_style_id, PK(model_year_id, body_style_id))`  
- `source_record(id, model_year_id, source, source_object_id?, raw_make, raw_model, raw_year, raw_category, row_hash?, file_name?, imported_at)`

### 2.2 Idempotent imports

We upsert by the unique keys above and keep a `source_record` for traceability.  
If `source_object_id` is present we deduplicate by `(source, source_object_id)`; otherwise we can use `row_hash`.

### 2.3 YAML-first configuration

All runtime config (datasource, JPA/Hibernate settings, Flyway) lives in `application.yml`.

### 2.4 Build & packaging

We build a runnable **fat JAR** with Maven and start the app using `java -jar`.  
(No special environment assumptions beyond a reachable PostgreSQL database.)

### 2.5 Blueprints (diagrams & docs) live in the repo

- **PlantUML** source: `src/main/resources/docs/planttext.yml`  
- **Rendered image (for quick viewing)**: `src/main/resources/docs/yml.png`  
- **ADRs**: `src/main/resources/docs/adr/` (this file is 001)

---

## 3) YAML configuration (what & why)

File: `src/main/resources/application.yml`

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/car_rest_service
    username: postgres
    password: 1234
    driver-class-name: org.postgresql.Driver

  sql:
    init:
      mode: never

  jpa:
    hibernate:
      ddl-auto: none
    show-sql: true

  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
    validate-on-migrate: false
```

**Explanation**

- `spring.datasource.*` — JDBC connection to PostgreSQL. Keep credentials out of Git in real deployments (env vars/secret store).
- `spring.sql.init.mode: never` — we do not run Spring’s simple SQL init; all schema changes are via Flyway migrations.
- `spring.jpa.hibernate.ddl-auto: none` — Hibernate **does not** auto-create/alter schema; Flyway is the single source of truth.
- `spring.jpa.show-sql: true` — useful during development to see executed SQL (disable in prod for noisy logs).
- `spring.flyway.*`  
  - `enabled: true` — run migrations on startup.  
  - `baseline-on-migrate: true` — allows applying migrations on a non-empty database by recording a baseline.  
  - `locations: classpath:db/migration` — where migration scripts live (e.g., `V1__init.sql`).  
  - `validate-on-migrate: false` — relax validation during dev; enable later when the pipeline is stable.

**Profiles (optional)**  
If we later add multiple environments (dev/test/prod), we’ll use `application-{profile}.yml` and set `SPRING_PROFILES_ACTIVE`.

---

## 4) Application assembly & run

**Source layout (key parts)**

```
pom.xml
src/
  main/
    java/
      node/axio/
        CarAppApplication.java      # Spring Boot initial entry point
    resources/
      application.yml               # runtime configuration
      db/migration/                 # Flyway SQL migrations (e.g., V1__init.sql)
      docs/
        planttext.yml               # PlantUML schema source (text)
        yml.png                     # rendered diagram for quick view
        adr/
          001_structure.md          # this ADR (to be committed)
```

**Database migrations**

- On startup, Flyway applies any new scripts under `classpath:db/migration`.
- We keep migrations additive and idempotent.  
- Typical naming: `V001__init.sql`, `V002__add_indexes.sql`, …

**Testing**

- Unit and integration tests go under `src/test/java`.
- For DB integration tests we can use a disposable Postgres instance or a shared dev DB.

---

## 5) Blueprints (“diagrams”) used

We track diagrams as **text** (easy to diff & review) and keep a rendered image for convenience.

- **Data model (ER/Class diagram)**  
  **Source**: `src/main/resources/docs/planttext.yml` (PlantUML syntax — despite the `.yml` extension, it’s a plain PlantUML text)  
  **Rendered**: `src/main/resources/docs/yml.png`  
  **How to regenerate**: paste the contents of `planttext.yml` into https://www.planttext.com/ (or any PlantUML renderer) and export an image; update `yml.png` in the repo.

- **ADRs**  
  This file is **001_structure**. New decisions go as `002_*.md`, `003_*.md`, etc.  
  Each ADR includes: Status, Context, Decision, Consequences, Alternatives.

- **(Optional, future)**  
  - Sequence diagrams for import flow  
  - REST API endpoints (OpenAPI / Swagger, and optionally a context diagram)  
  - Operations diagram (health checks, metrics, DB)

---

## 6) Consequences

**Pros**

- Simple query model: one row per model-year; fewer joins.
- Clear import semantics; duplicates prevented by unique keys and upserts.
- Config lives centrally in YAML; easy to override via env vars.
- Diagrams and ADRs live in the repo → versioned and reviewable.

**Cons**

- `model_name` is repeated for each year; acceptable for this dataset.  
  If we later need true “model family” attributes, we can introduce a separate `model_family` table without breaking the current API.

**Operational**

- Keep DB credentials out of the repo in non-dev environments.
- Turn off `show-sql` and enable stricter Flyway validation in CI/prod.
- Monitor Flyway errors on startup; they block the app from running until fixed.

---

## 7) Alternatives considered

- **Separate `Model` + `ModelYear` tables**  
  Rejected for now to avoid an extra hop in read queries. We can still migrate later if family-level attributes appear.

- **Range-based years (`start_year`–`end_year`)**  
  Rejected because body styles vary by year; a range complicates updates and queries.

- **Relying on ORM schema auto-generation**  
  Rejected. Flyway migrations are explicit, traceable, and safer.

---

## 8) How to extend safely

- Add new columns via Flyway migrations; never change existing column meanings silently.
- Any new data relationships should be reflected in **PlantUML** and a new **ADR** explaining the trade-offs.
- If we add search features, consider trigram or full-text indexes and document them in a focused ADR.

---

### Pointers in this repo

- **YAML**: `src/main/resources/application.yml`  
- **Diagrams**: `src/main/resources/docs/planttext.yml` → render to `src/main/resources/docs/yml.png`  
- **ADRs**: `src/main/resources/docs/adr/` (this file is **001**)  
- **Entry point**: `src/main/java/node/axio/CarAppApplication.java`  
- **Migrations**: `src/main/resources/db/migration/` (create `V001__init.sql` if not present)

---