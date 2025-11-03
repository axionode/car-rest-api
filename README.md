# car-rest-service

A **Car Database REST service** seed project. The service is designed to ingest CSV rows containing `Make`, `Model`, `Year`, `Category`, normalize them into a PostgreSQL schema, and expose read APIs (to be implemented). It uses Flyway for schema migrations and keeps an import audit trail.

---

## Tech stack & versions

**Build & runtime**
- **Java**: 17
- **Maven**: wrapper included (`./mvnw`)
- **Spring Boot (parent)**: 3.5.6

**Spring starters**
- spring-boot-starter-web (3.5.6)
- spring-boot-starter-data-jpa (3.5.6)
- spring-boot-starter-test (3.5.6)

**Database & migrations**
- PostgreSQL JDBC driver: `org.postgresql:postgresql` (runtime)
- Flyway Core: `org.flywaydb:flyway-core`
- Flyway PostgreSQL support: `org.flywaydb:flyway-database-postgresql`

**Build plugins**
- spring-boot-maven-plugin (via Spring Boot parent 3.5.6)

> Versions for Spring starters and the Boot plugin are managed by the Spring Boot parent POM (3.5.6). Java language level is 17 (see `pom.xml` `<java.version>` property).

---

## Configuration

Application config is in `src/main/resources/application.yml`:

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

**Notes**
- Hibernate does not auto-generate the schema (`ddl-auto: none`) — Flyway is the source of truth.  
- Keep real credentials outside source control (use env vars or a secrets manager).

---

## Build & run

```bash
# Build
./mvnw clean package

# Run
java -jar target/car-rest-service-*.jar
```

The app expects a running PostgreSQL instance reachable at the URL defined in `application.yml` (override via env vars if needed).

---

## Project layout

```
pom.xml
src/
  main/
    java/
      node/axio/
        CarAppApplication.java
    resources/
      application.yml
      db/migration/           # Flyway SQLs (create V001__init.sql here)
      docs/
        adr/
          001_structure.md    # ADR-001 (architecture, YAML, blueprints)
        planttext.yml         # PlantUML schema source
        yml.png               # Rendered diagram
```

---
