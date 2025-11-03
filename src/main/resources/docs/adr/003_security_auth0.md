# ADR-003: Secure Car Rest Service with OAuth2 Resource Server (Auth0) + Testing Strategy

- **Date:** 2025-10-27
- **Status:** Accepted
- **Owners:** Car Rest App team
- **Context:** Car Rest Service (Spring Boot 3.x, `node.axio.*`)
- **Related ADRs:** ADR-001 (structure), ADR-002 (web/controllers & build)

---

## 1. Problem & Goals

**Requirement** (current scope):
- `GET` endpoints **public**.
- `POST` endpoints **require authentication** (valid access token).
- No roles/RBAC yet (any authenticated user can POST).

We want the quickest, standard, provider-agnostic way to secure endpoints, and a reliable testing approach that does not depend on external networks.

---

## 2. Options Considered

1. **Auth0 (SaaS IdP) + Spring Security OAuth2 Resource Server (JWT)** ✅
2. **Keycloak (self‑hosted IdP) + Resource Server (JWT)**
3. **Spring Authorization Server** (run our own IdP)
4. **Do nothing** (reject)

**Decision drivers:**
- Time to deliver.
- Industry standard protocols (OAuth2/OIDC, JWT with JWKS).
- Minimal change to service code; provider-agnostic configuration.
- Ability to switch to Keycloak later with low effort.

**Decision:** Start with **Auth0** (fast to bootstrap). Keep code **provider-agnostic** using Spring Security’s OAuth2 Resource Server (JWT). Validate **issuer** and **audience** only; no roles yet.

---

## 3. High-level Design

The service acts as an **OAuth2 Resource Server**:
- Clients attach `Authorization: Bearer <access_token>` (RS256 signed).
- The API validates tokens **locally** using the issuer’s **OpenID discovery** + **JWKS** (no roundtrips for validation).
- We check:
  - `iss` (issuer) matches our configured `issuer-uri`.
  - `aud` (audience) contains our API identifier (via custom `AudienceValidator`).
  - default validations: signature, `exp`, etc.

**Authorization policy (current):**
- `GET /**` → `permitAll()`
- `POST /**` → `authenticated()`
- (We can later extend to `PUT/DELETE` as needed or require authorities.)

---

## 4. Implementation (Code Layout)

### 4.1. Dependencies (Maven)

Add under `<dependencies>` in `pom.xml`:

```xml
<!-- Security -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.security</groupId>
  <artifactId>spring-security-oauth2-jose</artifactId>
</dependency>

<!-- Tests -->
<dependency>
  <groupId>org.springframework.security</groupId>
  <artifactId>spring-security-test</artifactId>
  <scope>test</scope>
</dependency>
<dependency>
  <groupId>com.github.tomakehurst</groupId>
  <artifactId>wiremock-jre8</artifactId>
  <version>2.35.1</version>
  <scope>test</scope>
</dependency>
<dependency>
  <groupId>com.nimbusds</groupId>
  <artifactId>nimbus-jose-jwt</artifactId>
  <version>9.37</version>
  <scope>test</scope>
</dependency>
```

### 4.2. Configuration

Prefer **application properties** (env can override):

`src/main/resources/application.properties`
```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=https://<YOUR_TENANT>.auth0.com/
auth0.audience=https://car-rest-service.api
```

- `issuer-uri`: Auth0 Domain with trailing slash (must match `iss`).
- `auth0.audience`: API Identifier created in Auth0 (used in `aud` claim).

Environment overrides (optional):  
`SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI`, `AUTH0_AUDIENCE`

### 4.3. Security Beans

`src/main/java/node/axio/security/SecurityConfig.java`
- Defines `SecurityFilterChain`:
  - `GET` → permit all;
  - `POST` → authenticated;
  - disable CSRF (stateless REST);
  - enable `oauth2ResourceServer().jwt()`.
- Defines `JwtDecoder` using `issuer-uri` and an **AudienceValidator**.
- CORS defaults (relaxed; tighten for prod if needed).

`src/main/java/node/axio/security/AudienceValidator.java`
- Custom `OAuth2TokenValidator<Jwt>`: ensures `aud` contains configured `auth0.audience`.

> The code is minimal and relies on Spring Security defaults; no adapters from legacy Keycloak stack.

---

## 5. Testing Strategy

### 5.1. Keep existing Controller/Smoke tests stable
- For tests **not about security**, disable filters:
  ```java
  @AutoConfigureMockMvc(addFilters = false)
  ```
  This avoids unexpected 401/403 in business tests.

- For full-context smoke like `CarAppApplicationTests`, add:
  ```java
  @MockBean JwtDecoder jwtDecoder;
  ```
  to avoid env/Auth0 dependency when the context starts.

### 5.2. Integration tests on **real endpoints** (no test-only controllers)

`src/test/java/node/axio/security/SecurityEndpointsIT.java`
- Uses real endpoints (`/api/v1/cars`, `/api/v1/manufacturers`).
- Mocks `JwtDecoder` to accept any `Bearer` in a controlled test.
- Verifies:
  - public `GET` → 200
  - `POST` without token → 401
  - `POST` with token → 2xx

### 5.3. Realistic OIDC mock (discovery + JWKS + RS256)

`src/test/java/node/axio/security/SecurityOAuthWireMockIT.java`
- Spins up **WireMock** as local OIDC issuer:
  - Stubs `/.well-known/openid-configuration` and `/.well-known/jwks.json`.
- Generates **real RS256 signed JWT** with Nimbus (`nimbus-jose-jwt`).
- Overrides app properties at runtime via `@DynamicPropertySource`:
  - `spring.security.oauth2.resourceserver.jwt.issuer-uri` → mock issuer
  - `auth0.audience` → test audience
- Hits real endpoints:
  - `GET /api/v1/cars` → 200
  - `POST /api/v1/manufacturers` without token → 401
  - `POST /api/v1/manufacturers` with valid JWT → **not 401** (Security passed; controller decides final status)

This test exercises the full validation path (discovery → JWKS → signature → issuer/audience), closely mirroring production behavior without external network.

---

## 6. Operations & Local Run

- Create an Auth0 tenant (free OK), then:
  - Create **API**: set **Identifier** = audience (e.g., `https://car-rest-service.api`), algorithm **RS256**.
  - Use **Domain** as `issuer-uri` (e.g., `https://dev-XXXX.us.auth0.com/`).
- Local run options:
  - Put values into `application.properties` (recommended).
  - Or set env vars and run `mvn spring-boot:run`.

**curl examples:**
```bash
# Public GET (no token)
curl -i http://localhost:8080/api/v1/cars

# Protected POST (replace TOKEN)
curl -i -X POST http://localhost:8080/api/v1/manufacturers   -H "Authorization: Bearer $TOKEN"   -H "Content-Type: application/json"   -d '{"name":"Acme"}'
```

---

## 7. Alternatives & Migration

- **Keycloak** instead of Auth0:
  - Change `issuer-uri` to `http://<host>:<port>/realms/<realm>`.
  - Keep Resource Server config. For roles later, add claim converter reading `realm_access`/`resource_access`.
- **Spring Authorization Server**:
  - Full ownership of the IdP; significantly higher setup/ops effort.

We kept the service code **agnostic**, so switching issuers = mostly **config** + optional authority mapping.

---

## 8. Risks & Mitigations

- **SaaS dependency (Auth0)**: token issuance outage → already issued tokens still validate locally; consider short TTL and retries on token fetch in clients.
- **JWKS rotation**: Spring handles caching/fetch; monitor failures; keep reasonable timeouts.
- **Clock skew**: default tolerance is small; align servers’ time.
- **CORS**: currently permissive; restrict to frontend origin(s) before prod.
- **Logging**: avoid logging raw tokens; log only summary/origin.

---

## 9. Consequences

- Minimal code change; security enforced consistently at the filter level.
- Tests remain stable:
  - business tests disable filters;
  - security is verified via full-context tests (mocked decoder) and OIDC WireMock (discovery+JWKS).
- Clear path to RBAC later (map `permissions` or roles if needed).

---

## 10. Appendix (Key Snippets)

**Security rules:**
```java
.authorizeHttpRequests(auth -> auth
  .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
  .requestMatchers(HttpMethod.GET, "/**").permitAll()
  .requestMatchers(HttpMethod.POST, "/**").authenticated()
  .anyRequest().permitAll())
```

**Audience validation:**
```java
OAuth2TokenValidator<Jwt> validator =
  new DelegatingOAuth2TokenValidator<>(
    JwtValidators.createDefaultWithIssuer(issuer),
    new AudienceValidator(audience)
  );
```

---

### Summary

We secured the API using Spring Security’s OAuth2 Resource Server with Auth0 as issuer. `GET` remains public; `POST` requires a valid access token. Configuration is provider-agnostic (`issuer-uri` + `audience`). Tests are robust: business tests disable filters; security behavior is verified both with a mocked decoder and with a realistic OIDC WireMock setup (discovery + JWKS + RS256).
