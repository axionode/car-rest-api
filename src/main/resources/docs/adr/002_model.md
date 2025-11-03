# ADR-002: Normalize the domain model around `Model`, switch REST to stable UUIDs, standardize paging/sorting, and introduce audit logging

- **Status**: Accepted
- **Date**: 2025-10-18
- **Supersedes / builds on**: `001_structure.md`

---

## 1) Context

This ADR documents all architectural and API decisions taken from project start up to the completion of the **Web MVC controller tests**. It is the logical continuation of `001_structure.md` and should let a new engineer understand **where things live and how they work** without asking questions.

### Goals we aligned on
- Keep the top-level package layout **flat** and predictable:
  - `Controllers/`, `Services/`, `Contracts/`, `Domain/`, `Repositories/` (no subfolders).
  - For each domain concept (e.g., `Manufacturer`, `Model`, `ModelYear`) there is a same-named class in each layer (`ManufacturerController`, `ManufacturerService`, etc.).
- Follow **DDD, SRP, SOLID** principles: thin controllers, business in services, persistence in repositories.
- Make REST **resource-centric** with **stable identifiers**; avoid encoding business keys in URLs.
- Use Spring Data **`Pageable`/`Sort`** end-to-end instead of ad-hoc pagination/sorting parameters.
- Move input validation to **DTO annotations** (Bean Validation), not service code.
- Add simple, explainable **audit logging** for create/update/delete of model years.

---

## 2) Domain model (normalized)

We introduced a proper `Model` entity (immutable UUID id) and refactored `ModelYear` to reference it. Body styles remain separate with an explicit link entity. This normalization removes name-based coupling, supports safe rename, and makes uniqueness constraints correct.

### Entities

- **Manufacturer**
  - `id: UUID` (PK), `name: String` (unique)
- **Model**
  - `id: UUID` (PK), `manufacturer: Manufacturer` (FK), `name: String`
  - **Uniqueness**: `(manufacturer_id, name)`
- **ModelYear**
  - `id: UUID` (PK), `model: Model` (FK), `year: int`
  - **Uniqueness**: `(model_id, year)`
- **BodyStyle**
  - `id: UUID` (PK), `name: String` (unique, text)
- **ModelYearBodyStyle** (explicit link)
  - `(model_year_id, body_style_id)` composite PK
  - Chosen over `@ManyToMany` so we can extend the link with attributes later (e.g., market availability).
- **SourceRecord** (audit trail for ModelYear mutations)
  - `id: UUID`, optional `model_year_id`
  - `source`, `source_object_id`, raw fields (`raw_make`, `raw_model`, `raw_year`, `raw_category`)
  - `row_hash` (SHA-256 over relevant fields), `file_name`, `imported_at`

### Database constraints & cascades
- `ModelYear.model_id → Model.id` with **`ON DELETE CASCADE`**.
- `ModelYearBodyStyle` cascades on both sides.
- `SourceRecord.model_year_id` cascades on model year deletion.
- Indices on lookup columns (e.g., `model_year(model_id)`, `model_year(year)`).

---

## 3) REST API design

### General conventions
- Stable path params are **UUIDs**.
- Collections use `GET ...?page=&size=&sort=` driven by Spring Data **`Pageable`**.
- Default sorting specified with `@PageableDefault` / `@SortDefault` in controllers.
- Request validation is via **`@NotBlank`** etc. on DTOs in `Contracts/`; controllers are annotated with `@Validated`.
- Services throw **domain exceptions** (e.g., `NotFoundException`, `ConflictException`); controllers never construct HTTP codes directly—our global exception handler maps exceptions to HTTP status codes.

### Endpoints

#### Manufacturers
- `GET /api/v1/manufacturers`  
  Returns `PagedResponse<ManufacturerResponse>`; default sort: `name,asc`.
- `POST /api/v1/manufacturers`  
  Body: `ManufacturerCreateRequest { name @NotBlank }`  
  Returns `201 Created` + `ManufacturerResponse`.
- `GET /api/v1/manufacturers/{id}` → `ManufacturerResponse`.
- `PUT /api/v1/manufacturers/{id}`  
  Body: `ManufacturerUpdateRequest { name @NotBlank }`  
  Returns updated `ManufacturerResponse`.
- `DELETE /api/v1/manufacturers/{id}` → `204 No Content`.

#### Models (scoped by manufacturer)
- Base: `/api/v1/manufacturers/{manufacturerId}/models`
- `GET` (paged, default `name,asc`) → `Page<ModelResponse>` (includes `modelId`, `manufacturerId`, `modelName`, `yearsCount`).
- `POST` Body: `ModelCreateRequest { modelName @NotBlank }` → `201` + `ModelResponse`.
- `PUT /{modelId}` Body: `ModelUpdateRequest { newModelName @NotBlank }` → `ModelResponse`.
- `DELETE /{modelId}` → `204`.

#### Model years (scoped by model)
- Base: `/api/v1/manufacturers/{manufacturerId}/models/{modelId}/years`
- `GET` (paged, default `year,asc`) → `PagedResponse<ModelYearResponse>`.
- `POST` Body: `ModelYearCreateRequest { year:int, categories: [String] }` → `201` + `ModelYearResponse`.
- `PATCH` Body: `ModelYearUpdateRequest`  
  We currently support **changing categories** and (for now) **changing `year`** via `{ currentYear, newYear?, categories? }`.  
  Note: we discussed “year as identity (immutable)”. The team opted to keep `newYear` for now; a future ADR may flip it to Create+Delete.
- `DELETE` Query: `?year=YYYY` → `204`.

#### Car search (cross-resource)
- `GET /api/v1/cars`  
  Query: `manufacturer?`, `model?`, `minYear?`, `maxYear?`, `category?`, with `Pageable` (default `year,asc`).  
  Response: `PagedResponse<CarSearchItem>` where each item is a view `(manufacturer, modelName, year, categories)`.

---

## 4) Contracts (DTOs) and responses

- Requests:
  - `ManufacturerCreateRequest`, `ManufacturerUpdateRequest` — both `@NotBlank name`.
  - `ModelCreateRequest { modelName @NotBlank }`, `ModelUpdateRequest { newModelName @NotBlank }`.
  - `ModelYearCreateRequest { year, categories[] }`.
  - `ModelYearUpdateRequest { currentYear, newYear?, categories? }` (temporary flexibility).
  - `SearchCarsRequest { manufacturer?, model?, minYear?, maxYear?, category?, page, size }` (controllers still pass page/size for transparency, but sorting is purely `Pageable`).
- Responses:
  - `ManufacturerResponse { id, name }`
  - `ModelResponse { manufacturerId, modelName, yearsCount, modelId }`
  - `ModelYearResponse { id, manufacturerId, modelName, year, categories[] }`
  - `CarSearchItem { manufacturer, model, year, categories[] }`
  - `PagedResponse<T> { content, page, size, totalElements, totalPages, sort }`

Validation errors and domain exceptions are formatted by `GlobalExceptionHandler`.

---

## 5) Services: responsibilities & rules

- **Do not** reference HTTP concerns (`HttpStatus`) in services. Throw domain exceptions instead:
  - `NotFoundException` → 404
  - `ConflictException` → 409
- Normalize inputs in services (`trim()`), but **presence/blank checks live in DTO annotations**.
- Reuse helper methods:
  - `ManufacturerService.requireById(id)`
  - `ManufacturerService.requireByName(name)` (used by “create by names” convenience paths)
- `ModelYearService`:
  - Duplication check for `newYear` is done **in memory** while list of years is already loaded (avoid extra DB hit).
  - Category updates recreate link rows for simplicity and determinism.
  - **Audit logging** into `SourceRecord` on create/update/delete with `row_hash`.

---

## 6) Repositories and queries

- `ManufacturerRepository`:
  - `existsByNameIgnoreCase(name)`
- `ModelRepository`:
  - `findByManufacturer_Id(manufacturerId, Pageable)`
  - `existsByManufacturer_IdAndNameIgnoreCase(manufacturerId, name)`
  - `findByManufacturer_IdAndNameIgnoreCase(manufacturerId, name)`
- `ModelYearRepository`:
  - `findByModel_Id(modelId, Pageable)`
  - `existsByModel_IdAndYear(modelId, year)`
  - `countByModel_Id(modelId)`
  - `search(manufacturer, model, minYear, maxYear, category, Pageable)` — JPQL with `lower(...)` and `distinct` to avoid duplicates on multi-category joins.
- `BodyStyleRepository`:
  - `findByNameIgnoreCase(name)`; if not found, services create via `BodyStyle.ofName(name)`.
- `ModelYearBodyStyleRepository`:
  - `deleteByModelYear_Id(id)` (used by category reset).

---

## 7) Migrations (Flyway)—evolution summary

> Exact file names may differ; this summarizes the intent and what must be present in the codebase.

- **V001__init.sql**  
  Initial schema with `manufacturer`, `model_year`, `body_style`, `model_year_body_style`, `source_record`, indices and cascades.
- **V002__add_model_table.sql**  
  Introduces `model` table; refactors `model_year` to reference `model_id`.  
  - Adds `model (id, manufacturer_id, name)` with unique `(manufacturer_id, name)`.  
  - Adds `model_year.model_id`, populates it, sets `NOT NULL`.  
  - Replaces unique `(make_id, model_name, year)` with `(model_id, year)`.  
  - Drops old columns `make_id`, `model_name`.  
  - New FK `model_year.model_id → model.id` with `ON DELETE CASCADE`.  
- **Data migration notes**  
  When promoting to environments, ensure V002 runs exactly once; it is not idempotent across already-normalized schemas.

---

## 8) Cross-cutting concerns

### Exception handling
- A single `GlobalExceptionHandler` maps:
  - Validation errors → `400` with field errors array.
  - `NotFoundException` → `404`.
  - `ConflictException` → `409`.
  - Type mismatches (e.g., malformed UUID) → `400`.

### Audit logging (`SourceRecord`)
- **Create**: `source="api:create-model-year"`, captures make/model/year/categories, computes `row_hash`.
- **Update**: `source="api:update-model-year"`, records `oldYear->newYear` and categories (from request or current), `row_hash`.
- **Delete**: `source="api:delete-model-year"`, records final state before removal.
- Hashing is **SHA-256** over a deterministic concatenation to uniquely identify a logical row change.

---

## 9) Testing (Web MVC layer — completed in this phase)

We implemented focused **controller tests** (`@WebMvcTest`) that verify both:
1) Correct **parameter binding and `Pageable` defaults**, including the default sort (`year,asc` for `/cars`, `name,asc` for manufacturers, `name,asc` for models, `year,asc` for years).
2) Correct **HTTP mapping** of service results and errors.

Files:
- `CarsControllerTest`
  - Verifies default `year,asc`, multiple `sort` params, filter pass-through, and response shape.
  - Verifies `400` on invalid query parameter type.
- `ManufacturerControllerTest`
  - Verifies `201` create with body, paged list with default sort, `get`, `update`, `delete`.
  - Verifies validation `400`, conflict `409`, not-found `404`, bad UUID `400`.
- `ModelControllerTest`
  - Verifies models list paging/sort, create/rename/delete.
  - Verifies years list paging/sort, create, update, delete.
  - Verifies bad UUID `400`.

---

## 10) Consequences

### Positive
- Stable UUIDs in URLs eliminate encoding/decoding hacks and avoid breakage on rename.
- Normalized model enables correct uniqueness and efficient queries.
- Paging/sorting are uniform and leverage Spring infrastructure.
- Controllers are thin; services contain business logic; repositories focus on persistence.
- Validation is declarative on DTOs; error handling is consistent.
- We have auditability for critical mutations (`ModelYear`).

### Trade-offs and deferred decisions
- We kept `PATCH` for `ModelYear` capable of changing `year` to reduce short-term friction; the team may later enforce immutability and require **Create + Delete** for year changes.
- We chose an explicit link entity (`ModelYearBodyStyle`) over `@ManyToMany` to keep future options open; slightly more code today, far more flexibility tomorrow.
- `PagedResponse<T>` remains our standard collection wrapper to keep clients stable; we still pass through `Pageable` in controllers.

---

## 11) How to find things (filesystem map)

- `Controllers/`
  - `ManufacturerController`, `ModelController`, `CarsController`, `GlobalExceptionHandler`
- `Services/`
  - `ManufacturerService`, `ModelService`, `ModelYearService`, `CarsService`
- `Contracts/`
  - Requests: `ManufacturerCreateRequest`, `ManufacturerUpdateRequest`, `ModelCreateRequest`, `ModelUpdateRequest`, `ModelYearCreateRequest`, `ModelYearUpdateRequest`, `SearchCarsRequest`
  - Responses: `ManufacturerResponse`, `ModelResponse`, `ModelYearResponse`, `CarSearchItem`, `PagedResponse<T>`
- `Domain/`
  - Entities: `Manufacturer`, `Model`, `ModelYear`, `BodyStyle`, `ModelYearBodyStyle`, `SourceRecord`
  - Exceptions: `NotFoundException`, `ConflictException`
- `Repositories/`
  - Spring Data interfaces for each entity; `ModelYearRepository` includes the `search(...)` JPQL
- `resources/db/migration/`
  - `V001__init.sql`, `V002__add_model_table.sql`
---

## 12) Appendix — sample requests

- `GET /api/v1/cars?page=0&size=20&sort=year,asc&manufacturer=toyota&model=corolla&minYear=2000&maxYear=2010&category=sedan`
- `POST /api/v1/manufacturers {"name":"Toyota"}`
- `POST /api/v1/manufacturers/{manufacturerId}/models {"modelName":"Corolla"}`
- `POST /api/v1/manufacturers/{manufacturerId}/models/{modelId}/years {"year":2005,"categories":["sedan","wagon"]}`
- `PATCH /api/v1/manufacturers/{manufacturerId}/models/{modelId}/years {"currentYear":2005,"newYear":2006,"categories":["sedan"]}`

---
