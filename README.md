# Home Repair Service Hub — Spring Boot Lab 03

Spring Boot REST API extending **Lab 02** (`CustomerProfile` and `RepairRequest`) with strict Jakarta Bean Validation, database-backed pagination, custom exception classes, and centralized error handling backed by PostgreSQL.

- **Application name:** `Home Repair Service Hub`
- **Base package:** `edu.sst.homerepairservicehub`
- **Entry point:** `edu.sst.homerepairservicehub.HomeRepairServiceHubApplication`
- **Stack:** Java 21 target (verified on JDK 25.0.2), Spring Boot 4.1.2 (`webmvc`, `data-jpa`, `validation`), PostgreSQL 18, Maven Wrapper (`3.10.0`)

## Scope

Included in Lab 03:
- Both Lab 02 modules (`CustomerProfile` at `/api/profiles`, `RepairRequest` at `/api/listings`) with all existing routes and method names preserved
- Jakarta Bean Validation on request DTOs (including nested tag values and trimmed-length rules via `@TrimmedSize`), path variables (`id`, `ownerId`), and query parameters (`tag`, `page`, `size`)
- Database-backed pagination with `Pageable` and `CustomerProfilePageResponse` / `RepairRequestPageResponse` across all five collection endpoints (sorted by `id ASC`)
- Custom exceptions in `edu.sst.homerepairservicehub.exception` and centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) returning structured `ErrorResponse` JSON (plus specific handlers preserving framework HTTP errors like `405` and `415`)
- Updated Postman collection with `pm.test(...)` assertions on all 33 requests at [`postman/Home_Repair_Service_Hub_Lab03.postman_collection.json`](postman/Home_Repair_Service_Hub_Lab03.postman_collection.json)

Explicitly deferred to later labs:
- Provider accounts, quotes, bookings, private addresses, job tracking, authentication, and authorization

## Project Structure

```text
src/main/java/edu/sst/homerepairservicehub/
├── HomeRepairServiceHubApplication.java
├── controller/
│   ├── CustomerProfileController.java
│   └── RepairRequestController.java
├── dto/
│   ├── CustomerProfileCreateRequest.java
│   ├── CustomerProfilePageResponse.java
│   ├── CustomerProfilePatchRequest.java
│   ├── CustomerProfileReplaceRequest.java
│   ├── CustomerProfileResponse.java
│   ├── ErrorResponse.java
│   ├── RepairRequestCreateRequest.java
│   ├── RepairRequestPageResponse.java
│   ├── RepairRequestPatchRequest.java
│   ├── RepairRequestReplaceRequest.java
│   └── RepairRequestResponse.java
├── entity/
│   ├── CustomerProfile.java
│   └── RepairRequest.java
├── exception/
│   ├── CustomerProfileNotFoundException.java
│   ├── DuplicateCustomerProfileEmailException.java
│   ├── GlobalExceptionHandler.java
│   ├── InvalidRequestException.java
│   └── RepairRequestNotFoundException.java
├── repository/
│   ├── CustomerProfileRepository.java
│   └── RepairRequestRepository.java
├── service/
│   ├── CustomerProfileService.java
│   └── RepairRequestService.java
└── validation/
    ├── TrimmedSize.java
    └── TrimmedSizeValidator.java
```

## Setup and Database Instructions

### 1. Create the PostgreSQL database

Ensure PostgreSQL is running on `localhost:5432`, then create the database:

```powershell
psql -h localhost -p 5432 -U postgres -c "CREATE DATABASE home_repair_service_hub;"
```

Tables (`customer_profiles`, `customer_profile_tags`, `repair_requests`, `repair_request_tags`) are created/updated automatically by Hibernate (`spring.jpa.hibernate.ddl-auto=update`). Unique profile emails are enforced in PostgreSQL via `uk_customer_profiles_email`.

### 2. Configure environment variables

Copy [`.env.example`](.env.example) as a reference and set environment variables in your shell (no credentials are committed to Git):

| Variable | Default | Description |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/home_repair_service_hub` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | *(empty)* | Database password |
| `SERVER_PORT` | `8080` | HTTP server port |

### 3. Build, test, and run

```powershell
# Run unit and WebMvc tests (no running DB required)
.\mvnw.cmd test        # macOS/Linux: ./mvnw test

# Package executable JAR
.\mvnw.cmd -DskipTests package

# Start the application
java -jar target/home-repair-service-hub-0.0.1-SNAPSHOT.jar
```

## Validation Rules

| Field / Parameter | Rule |
| --- | --- |
| `name` (profile) / `title` (listing) | Required, nonblank, **2 to 100** chars after trimming |
| `email` (profile) | Required, valid email format, at most **254** chars (untrimmed whitespace rejected) |
| `description` (profile & listing) | Required, nonblank, **5 to 1000** chars after trimming |
| `tags` (profile & listing) | Array required (`@NotNull`), **0 to 10** tags, each nonblank and **1 to 40** chars after trimming |
| `ownerId` (listing create/replace) | Required, positive integer |
| `id` / `ownerId` path variables | Positive integer (`<= 0` returns `400`; non-numeric returns `400`; valid missing ID returns `404`) |
| `tag` search query param | Required, trimmed, nonblank, **1 to 40** chars |
| `page` / `size` query params | `page` default `0` (min `0`); `size` default `10` (range `1` to `100`) |
| `PATCH` body rules | Explicit `null` rejected (`400`) with field key; `tags: []` clears tags; omitted fields preserved; empty `{}` is a valid `200` no-op |

## API Endpoints

### `CustomerProfileController` (`/api/profiles`)

| HTTP | Path | Java Method | Return DTO | Validation |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `CustomerProfileResponse` (`201`) | `CreateRequest` |
| `GET` | `/api/profiles` | `findAll` | `CustomerProfilePageResponse` (`200`) | `page`, `size` |
| `GET` | `/api/profiles/{id}` | `findById` | `CustomerProfileResponse` (`200`) | Positive `id` |
| `PUT` | `/api/profiles/{id}` | `replace` | `CustomerProfileResponse` (`200`) | Positive `id` + `ReplaceRequest` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `CustomerProfileResponse` (`200`) | Positive `id` + `PatchRequest` |
| `GET` | `/api/profiles/search` | `searchByTag` | `CustomerProfilePageResponse` (`200`) | `tag`, `page`, `size` |

### `RepairRequestController` (`/api/listings`)

| HTTP | Path | Java Method | Return DTO | Validation |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `RepairRequestResponse` (`201`) | `CreateRequest` |
| `GET` | `/api/listings` | `findAll` | `RepairRequestPageResponse` (`200`) | `page`, `size` |
| `GET` | `/api/listings/{id}` | `findById` | `RepairRequestResponse` (`200`) | Positive `id` |
| `PUT` | `/api/listings/{id}` | `replace` | `RepairRequestResponse` (`200`) | Positive `id` + `ReplaceRequest` |
| `PATCH` | `/api/listings/{id}` | `patch` | `RepairRequestResponse` (`200`) | Positive `id` + `PatchRequest` |
| `GET` | `/api/listings/search` | `searchByTag` | `RepairRequestPageResponse` (`200`) | `tag`, `page`, `size` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `RepairRequestPageResponse` (`200`) | Positive `ownerId`, `page`, `size` |

## Pagination and Error Response Formats

### Page DTOs (`CustomerProfilePageResponse`, `RepairRequestPageResponse`)

```json
{
  "content": [
    {
      "id": 1,
      "title": "Leaking kitchen tap",
      "description": "Kitchen tap leaks at the base",
      "tags": ["plumbing"],
      "ownerId": 1
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

- When `totalElements == 0` (even if `page > 0`), `content` is `[]`, `totalPages` is `0`, and both `first` and `last` are `true`.
- For an out-of-range page on a non-empty dataset, `content` is `[]` with accurate `totalElements`, `totalPages`, `first`, and `last`.
- Repositories filter before pagination using explicit distinct `countQuery` expressions for `findDistinctByTag` and sort consistently by `id ASC`.

### `ErrorResponse` (`GlobalExceptionHandler`)

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "name": "name must be between 2 and 100 characters after trimming",
    "tags[1]": "each tag must be between 1 and 40 characters after trimming"
  }
}
```

Handled exceptions in `GlobalExceptionHandler`:
- `handleCustomerProfileNotFound` (`CustomerProfileNotFoundException`) -> `404`
- `handleRepairRequestNotFound` (`RepairRequestNotFoundException`) -> `404`
- `handleDuplicateCustomerProfileEmail` (`DuplicateCustomerProfileEmailException`) -> `409`
- `handleInvalidRequest` (`InvalidRequestException`) -> `400`
- `handleBodyValidation` (`MethodArgumentNotValidException`) -> `400`
- `handleParameterValidation` (`ConstraintViolationException`, `HandlerMethodValidationException`, unwrapping `ParameterErrors` so `PUT`/`PATCH` bodies return field-level keys) -> `400`
- `handleMalformedRequest` (`HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`) -> `400`
- Framework HTTP error handlers preserving `405`, `415`, `406`, and `404` (`NoResourceFoundException`)
- `catchAll` (`Exception`) -> `500` with safe message `"Internal server error"`, `errors: {}`, and server-side logging

## Design Decisions

- **Trimmed-length Jakarta validation:** `@TrimmedSize` validates length *after trimming* so inputs like `" a "` (raw length 3, trimmed length 1) are rejected while `"  " + 100-char-name + "  "` is accepted and trimmed before saving.
- **Explicit `null` vs omitted vs `[]` in `PATCH`:** Setter-driven presence flags distinguish omitted fields (preserved), explicit `null` (rejected with `400` and field key via `InvalidRequestException`), and `tags: []` (clears tags). Empty `{}` is a valid no-op returning `200`.
- **`ParameterErrors` unwrapping in Spring Boot 4:** When a controller method combines a constrained `@PathVariable` with `@Valid @RequestBody`, Spring Framework 7 reports body field errors inside `HandlerMethodValidationException` as `ParameterErrors`. Unwrapping them ensures `PUT` and `PATCH` return exact field keys (`name`, `tags[1]`, etc.) instead of `request`.
- **No crash endpoint in production:** `catchAll` is verified by simulating an unexpected `RuntimeException` in automated tests (`CustomerProfileControllerTest` and `GlobalExceptionHandlerTest`).
- **Database uniqueness and rollback:** Email collisions are checked via `findByEmailIgnoreCase` and backed by `uk_customer_profiles_email` (translating `DataIntegrityViolationException` to `DuplicateCustomerProfileEmailException`). Failed transactional requests leave stored data unchanged.

## Verification Results

### Automated tests (`.\mvnw.cmd -o test`)

- **Result:** `38` run, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESS`)
  - `CustomerProfileControllerTest` (`@WebMvcTest`): `9` passed (including trimmed boundary, invalid nested tags, malformed JSON, `405`, `415`, and simulated unexpected `RuntimeException` -> safe `500`)
  - `RepairRequestControllerTest` (`@WebMvcTest`): `6` passed
  - `GlobalExceptionHandlerTest`: `3` passed (including `ConstraintViolationException`, `InvalidRequestException`, and `catchAll`)
  - `CustomerProfileServiceTest`: `11` passed
  - `RepairRequestServiceTest`: `9` passed

### Live PostgreSQL & restart verification (2026-12-23)

Ran against `target/home-repair-service-hub-0.0.1-SNAPSHOT.jar` connected to PostgreSQL 18 (`jdbc:postgresql://localhost:5432/home_repair_service_hub`):

- **Result:** `38` passed, `0` failed (`total 38`)
  - Reused/verified `Sam Patel` (`id=1`) and `Leaking kitchen tap` (`id=1`); duplicate mixed-case email `SAM@example.test` -> `409`
  - Invalid `POST`, `PUT`, and `PATCH` payloads (trimmed lengths, `>10` tags, blank nested `tags[1]`, explicit `null` `name`/`tags`/`ownerId`) -> `400` `ErrorResponse` with exact field keys
  - Empty `PATCH` `{}` no-op -> `200`; `PATCH` `{"tags":[]}` cleared tags on both profile and listing -> `200`; `PUT` restored both -> `200`
  - Invalid IDs (`0`, `-1`, `abc`), paging (`page=-1`, `size=101`), search tags (missing, blank, `>40` chars), malformed JSON -> `400`; `DELETE` -> `405`; `text/plain` -> `415`
  - Missing profile, listing, and unknown owner lookups -> `404`
  - All 5 paginated routes returned exact `PageResponse` shape (`total=1` for mixed-case `NoRtH-dIsTrIcT` and `PlUmBiNg`)
  - Empty search (`page=2`) -> `{"content":[],"page":2,"size":10,"totalElements":0,"totalPages":0,"first":true,"last":true}`
  - Out-of-range non-empty page (`page=5`) -> `{"content":[],"page":5,"size":10,"totalElements":1,"totalPages":1,"first":false,"last":true}`
  - **Restart persistence (stopped JVM, started fresh process):**
    - `GET /api/profiles/1` -> `200` `{"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}`
    - `GET /api/listings/1` -> `200` `{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}`
    - `GET /api/listings/search?tag=plumbing&page=0&size=10` -> `200` `{"content":[{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}],"page":0,"size":10,"totalElements":1,"totalPages":1,"first":true,"last":true}`
