# ADR-004 — OpenAPI v3 & API Documentation Standard (SpringDoc v2)

**Status:** Accepted  
**Date:** 2025-10-30  
**Scope:** car-rest-service

## Decision
Adopt SpringDoc v2 to generate and publish an OpenAPI v3 specification for the service, expose Swagger UI for interactive exploration, declare a global JWT Bearer auth scheme aligned with Auth0, and automate exporting the latest OpenAPI spec and a Postman collection into `docs/`.

## Context
- We need consistent, up-to-date API docs with clear security requirements.
- API endpoints are protected by Auth0 JWT. Documentation must surface an **Authorize** flow.
- Postman collections are required for manual testing and handover.
- We must keep `/actuator/health` open for liveness checks, while leaving all other endpoints protected.

## Options Considered
1) **No auto-docs** — static hand-written docs.  
2) **Swagger annotations only** — without SpringDoc.  
3) **SpringDoc v2 + annotations** — auto-gen spec from code, Swagger UI, grouping, and JWT scheme.

**Chosen:** Option 3 — SpringDoc v2 with annotations and JWT Bearer security.

## Consequences
- Pros: Single source of truth, easy discovery via Swagger UI, secure-by-default with JWT, auto-export to versioned files.
- Cons: Extra plugin to export spec requires the app to be running during `mvn verify` (or a prepared task/profile).

---

## Implementation Summary

### 1) Build (Maven)
**Dependencies (excerpt):**
```xml
<dependency>
  <groupId>org.springdoc</groupId>
  <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
  <version>2.8.13</version>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
```

**Plugin (export OpenAPI to `docs/openapi`)**
```xml
<plugin>
  <groupId>org.springdoc</groupId>
  <artifactId>springdoc-openapi-maven-plugin</artifactId>
  <version>1.5</version>
  <executions>
    <execution>
      <phase>verify</phase>
      <goals><goal>generate</goal></goals>
      <configuration>
        <apiDocsUrl>http://localhost:8080/v3/api-docs.yaml</apiDocsUrl>
        <outputDir>${project.basedir}/docs/openapi</outputDir>
        <outputFileName>car-rest-service-openapi.yaml</outputFileName>
      </configuration>
    </execution>
  </executions>
</plugin>
```

Notes:
- We removed duplicate/conflicting security dependencies and rely on Spring Boot BOM-managed versions.
- H2 stays in **test** scope only.

### 2) Runtime configuration
**Open endpoints and Swagger UI:**
```yaml
springdoc:
  api-docs:
    enabled: true
    path: /v3/api-docs
  swagger-ui:
    enabled: true
    path: /swagger-ui.html
    persist-authorization: true
```

**Security & Actuator:**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info
endpoint:
  health:
    show-details: never
    show-components: never
```

**Datasource policy:**
- Default profile uses PostgreSQL (real credentials provided through env or application.yml).
- H2 is restricted to tests via `src/test/resources/application.properties`.

### 3) Security Rules
`SecurityConfig` allows docs and health, secures everything else:
```java
http.authorizeHttpRequests(auth -> auth
    .requestMatchers(HttpMethod.GET, "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
    .requestMatchers("/actuator/health").permitAll()
    .requestMatchers("/actuator/**").authenticated()
    .anyRequest().authenticated()
);
http.oauth2ResourceServer(oauth2 -> oauth2.jwt());
```

JWT decoder uses `issuer-uri` from Auth0 and validates `audience`:
```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://<your-tenant>.us.auth0.com/
auth0:
  audience: https://car-rest-service.api
```

### 4) OpenAPI Bootstrap
`OpenApiConfig` defines API metadata, grouping and global JWT Bearer scheme:
```java
@OpenAPIDefinition(
  info = @Info(title = "Car Rest Service API", version = "v1"),
  security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
  name = "bearerAuth",
  type = SecuritySchemeType.HTTP,
  scheme = "bearer",
  bearerFormat = "JWT"
)
@Bean
public GroupedOpenApi apiV1() {
  return GroupedOpenApi.builder()
      .group("v1")
      .packagesToScan("node.axio.controllers")
      .pathsToMatch("/api/v1/**")
      .build();
}
```

### 5) Controller Annotation Pass
We added minimal but meaningful OpenAPI annotations:

- `ModelCreateRequest` fields annotated with `@Schema(description=..., example=...)`.
- `ModelController#create` now declares additional responses: `400`, `404`, `409` (validation, not found, duplicate model).
- `CarsController#search` now includes `400`, `401`, `403`, `500`, `503` to reflect client auth and potential infra issues.

This improves the generated spec, client SDKs and the Swagger UI experience.

### 6) Endpoints Behavior
- Public (no token): `/swagger-ui.html`, `/v3/api-docs/**`, `/actuator/health`
- Protected (JWT required): all `/api/v1/**`, other `/actuator/**`

How to authorize in Swagger UI: press **Authorize**, paste raw JWT (without `Bearer `), confirm.

### 7) Export Artifacts
- OpenAPI spec → `docs/openapi/car-rest-service-openapi.yaml` via `mvn -U clean verify` while the app is running locally.
- Postman collection → export from Swagger UI/OpenAPI import and save to `docs/postman/car-rest-service.postman_collection.json`.

---

## Files Added / Modified
- Added: `src/main/java/node/axio/config/OpenApiConfig.java`
- Modified: `src/main/java/node/axio/security/SecurityConfig.java` (permit docs + health)
- Modified: `src/main/java/node/axio/controllers/ModelController.java` (responses for 400/404/409)
- Modified: `src/main/java/node/axio/controllers/CarsController.java` (responses for 400/401/403/500/503)
- Modified: `src/main/java/node/axio/contracts/ModelCreateRequest.java` (`@Schema` on fields)
- Modified: `pom.xml` (springdoc starter, plugin 1.5, cleaned security deps)
- Modified: `src/main/resources/application.yml` (springdoc paths, management exposure, OAuth2 issuer/audience placeholders)
- Test-only: `src/test/resources/application.properties` (H2, disabled Flyway in tests)

---

## Migration Notes
1) Replace POM as specified; run `mvn -U clean package` to fetch aligned dependencies.  
2) Ensure production creds are provided via environment or a secure config store.  
3) If `spring.profiles.active=test` is set globally in your IDE run config, remove it for normal runs.  
4) Start the app, visit `/swagger-ui.html`.  
5) Export OpenAPI and Postman artifacts into `docs/`.
