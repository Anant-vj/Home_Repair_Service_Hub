# Home Repair Service Hub — Spring Boot Lab 02

Spring Boot REST API implementing the two persisted Lab 02 modules—**`CustomerProfile`** and **`RepairRequest`**—backed by PostgreSQL and DTO-based APIs.

- **Application name:** `Home Repair Service Hub`
- **Base package:** `edu.sst.homerepairservicehub`
- **Entry point:** `edu.sst.homerepairservicehub.HomeRepairServiceHubApplication`
- **Stack:** Java 21 target (verified on JDK 25.0.2), Spring Boot 4.1.2 (`webmvc`, `data-jpa`, `validation`), PostgreSQL 18, Maven

## Scope

Included in Lab 02:
- `CustomerProfile` (`/api/profiles`) and `RepairRequest` (`/api/listings`) modules with controller, service, JPA repository, entity, and DTO layers
- Persisted many-to-one JPA relationship (`RepairRequest.owner` -> `CustomerProfile`)
- Case-insensitive unique email enforcement and case-insensitive exact-tag JPQL searches returning distinct records
- `PUT` full-state replacement and `PATCH` partial updates with explicit `null` detection
- Postman collection at [`postman/Home_Repair_Service_Hub_Lab02.postman_collection.json`](postman/Home_Repair_Service_Hub_Lab02.postman_collection.json)

Explicitly out of scope for Lab 02 (left for later labs):
- Provider accounts, quotes, bookings, private addresses, and job tracking
- Authentication, pagination, and a global error handler (`@ControllerAdvice` / `@RestControllerAdvice` is intentionally omitted; errors use `ResponseStatusException` and Spring Boot's default error handling with `server.error.include-message=always`)

## Project Structure

```text
src/main/java/edu/sst/homerepairservicehub/
├── HomeRepairServiceHubApplication.java
├── controller/
│   ├── CustomerProfileController.java
│   └── RepairRequestController.java
├── dto/
│   ├── CustomerProfileCreateRequest.java
│   ├── CustomerProfilePatchRequest.java
│   ├── CustomerProfileReplaceRequest.java
│   ├── CustomerProfileResponse.java
│   ├── RepairRequestCreateRequest.java
│   ├── RepairRequestPatchRequest.java
│   ├── RepairRequestReplaceRequest.java
│   └── RepairRequestResponse.java
├── entity/
│   ├── CustomerProfile.java
│   └── RepairRequest.java
├── repository/
│   ├── CustomerProfileRepository.java
│   └── RepairRequestRepository.java
└── service/
    ├── CustomerProfileService.java
    └── RepairRequestService.java
```

## Setup and Database Instructions

### 1. Create the PostgreSQL database

Ensure PostgreSQL is running on `localhost:5432`, then create the database:

```powershell
psql -h localhost -p 5432 -U postgres -c "CREATE DATABASE home_repair_service_hub;"
```

Tables (`customer_profiles`, `customer_profile_tags`, `repair_requests`, `repair_request_tags`) are created and updated automatically by Hibernate (`spring.jpa.hibernate.ddl-auto=update`), with all records persisted across restarts.

### 2. Configure environment variables

Copy [`.env.example`](.env.example) as a reference and set environment variables in your shell (no credentials are committed to Git):

| Variable | Default | Description |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/home_repair_service_hub` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | *(empty)* | Database password |
| `SERVER_PORT` | `8080` | HTTP server port |

PowerShell example:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/home_repair_service_hub"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<your-password>"
```

### 3. Build, test, and run

```powershell
# Run unit and WebMvc tests (no running DB required)
.\mvnw.cmd test        # macOS/Linux: ./mvnw test

# Package executable JAR
.\mvnw.cmd -DskipTests package

# Start the application
java -jar target/home-repair-service-hub-0.0.1-SNAPSHOT.jar
```

The repository includes the Maven Wrapper (`mvnw`, `mvnw.cmd`, and `.mvn/wrapper`), configured for Maven `3.10.0`, so no global Maven installation is required.

## API Endpoints

### `CustomerProfileController` (`/api/profiles`)

| HTTP | Path | Java Method | Success | Common Errors |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` | `400` invalid input, `409` duplicate email |
| `GET` | `/api/profiles` | `findAll` | `200 OK` (`[]` if empty) | — |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | `404` missing profile |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | `400` invalid input, `404` missing profile, `409` duplicate email |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | `400` invalid input or explicit `null`, `404` missing profile, `409` duplicate email |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` (`[]` if no match) | `400` missing/blank `tag` |

### `RepairRequestController` (`/api/listings`)

| HTTP | Path | Java Method | Success | Common Errors |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` | `400` invalid input, `404` unknown `ownerId` |
| `GET` | `/api/listings` | `findAll` | `200 OK` (`[]` if empty) | — |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | `404` missing listing |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | `400` invalid input, `404` missing listing or owner |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | `400` invalid input or explicit `null`, `404` missing listing or owner |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` (`[]` if no match) | `400` missing/blank `tag` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` (`[]` if owner has no listings) | `404` unknown owner |

## Sample Walkthrough (`Sam Patel` & `Leaking kitchen tap`)

Create customer profile (`201 Created`):

```http
POST /api/profiles
Content-Type: application/json

{
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"]
}
```

Response:

```json
{
  "id": 1,
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"]
}
```

Create repair request under Sam Patel (`201 Created`):

```http
POST /api/listings
Content-Type: application/json

{
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "ownerId": 1
}
```

Response:

```json
{
  "id": 1,
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "ownerId": 1
}
```

Find both records by mixed-case exact tag, then list by owner:

```http
GET /api/profiles/search?tag=NoRtH-dIsTrIcT
GET /api/listings/search?tag=PlUmBiNg
GET /api/listings/by-owner/1
```

Partial update (`PATCH`) modifying only `description` while preserving `name`, `email`, `tags`, and `id`:

```http
PATCH /api/profiles/1
Content-Type: application/json

{
  "description": "Customer in North District (patched)"
}
```

Explicit `null` in `PATCH` (rejected with `400 Bad Request`):

```http
PATCH /api/profiles/1
Content-Type: application/json

{
  "name": null
}
```

Full replacement (`PUT`) supplying all editable fields while preserving the generated `id`:

```http
PUT /api/listings/1
Content-Type: application/json

{
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "ownerId": 1
}
```

## DTO and Design Decisions

- **Separate DTOs per operation:** Each module defines distinct `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs in `edu.sst.homerepairservicehub.dto`. Entities never leave the service layer.
- **Generated IDs stay read-only:** Request DTOs omit `id`, and entities do not expose `setId`, guaranteeing `PUT` and `PATCH` always preserve generated IDs.
- **Foreign key exposure via `ownerId`:** `RepairRequest` stores a lazy `@ManyToOne(optional = false)` reference named `owner` (supporting `RepairRequestRepository.findByOwner_Id`), while DTOs expose only `ownerId`. `RepairRequestService.findByOwnerId` checks `customerProfileRepository.existsById(ownerId)` first and returns `404` for unknown owners.
- **Email uniqueness and normalization:** Contact emails are trimmed and lowercased before persistence, backed by both `findByEmailIgnoreCase` checks in the service (excluding the current record ID on updates) and a unique database constraint (`uk_customer_profiles_email`). Duplicate emails return `409 Conflict`, including case-variant duplicates like `SAM@example.test`. Concurrent insert violations are caught via `saveAndFlush` + `DataIntegrityViolationException` and mapped to `409`.
- **Tag normalization and JPQL search:** Tags are required (`@NotEmpty`), trimmed, bounded to 100 chars, and deduplicated case-insensitively while preserving the first-seen casing. Both repositories define `findDistinctByTag` with bound parameter `:tag`, `LOWER(t) = LOWER(:tag)` (complete-tag, case-insensitive match), and `SELECT DISTINCT`.
- **Explicit `null` handling in `PATCH`:** Unlike plain records/POJOs where an omitted JSON field and an explicit `null` both deserialize to `null`, `CustomerProfilePatchRequest` and `RepairRequestPatchRequest` use setter-driven presence flags (`nameProvided`, `emailProvided`, `descriptionProvided`, `tagsProvided`, `titleProvided`, `ownerIdProvided`):
  - **Omitted field:** flag stays `false`, existing value is preserved.
  - **Explicit `null`:** Jackson invokes the setter, flag becomes `true` with value `null`, and the service rejects it with `400 Bad Request` because all domain fields are non-null.
  - **Empty JSON `{}`:** no flags are set, returns `200 OK` with the record unchanged.
- **Deterministic list ordering:** `findAll` sorts by `id ASC` (`Sort.by`), JPQL tag queries include `ORDER BY id`, and `findByOwnerId` sorts by `id` in the service so PostgreSQL row updates do not scramble response order.
- **Unidirectional `@ManyToOne`:** `RepairRequest` owns the foreign key to `CustomerProfile` without a bidirectional `@OneToMany` collection, avoiding accidental cascading or serialization recursion while keeping the schema normalized.

## Postman Request Checklist

Import [`postman/Home_Repair_Service_Hub_Lab02.postman_collection.json`](postman/Home_Repair_Service_Hub_Lab02.postman_collection.json) (variables: `baseUrl`, `profileId`, `listingId`). It covers:

- `POST /api/profiles` — create `Sam Patel` (`201`), duplicate mixed-case email (`409`), invalid input (`400`)
- `GET /api/profiles`, `GET /api/profiles/{id}` (`200`), missing ID (`404`)
- `GET /api/profiles/search` — mixed-case match (`200`), non-matching partial tag (`200 []`)
- `PATCH /api/profiles/{id}` — single-field update (`200`), explicit `null` (`400`)
- `PUT /api/profiles/{id}` — full replace preserving ID (`200`)
- `POST /api/listings` — create `Leaking kitchen tap` (`201`), unknown owner (`404`), invalid input (`400`)
- `GET /api/listings`, `GET /api/listings/{id}` (`200`), missing ID (`404`)
- `GET /api/listings/search` — mixed-case match (`200`), non-matching partial tag (`200 []`)
- `GET /api/listings/by-owner/{ownerId}` — existing owner (`200`), unknown owner (`404`)
- `PATCH /api/listings/{id}` — single-field update (`200`), explicit `null` (`400`)
- `PUT /api/listings/{id}` — full replace preserving ID (`200`)

## Verification Results

### Automated tests (`mvn -o test`)

- **Result:** `29` run, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESS`)
  - `CustomerProfileControllerTest` (`@WebMvcTest`): `8` passed
  - `RepairRequestControllerTest` (`@WebMvcTest`): `6` passed
  - `CustomerProfileServiceTest` (Mockito): `8` passed
  - `RepairRequestServiceTest` (Mockito): `7` passed

### Live PostgreSQL API & restart verification (2026-12-19)

Ran against `target/home-repair-service-hub-0.0.1-SNAPSHOT.jar` connected to PostgreSQL 18 (`jdbc:postgresql://localhost:5432/home_repair_service_hub`):

- **Result:** `28` passed, `0` failed (`total 28`)
  - `POST /api/profiles` (`Sam Patel`) -> `201` (`id=1`, DTO fields verified)
  - `POST /api/profiles` duplicate email (`SAM@example.test`) -> `409`
  - `POST /api/profiles` invalid input -> `400`
  - `GET /api/profiles` -> `200`, `GET /api/profiles/1` -> `200`, `GET /api/profiles/999999` -> `404`
  - `GET /api/profiles/search?tag=NoRtH-dIsTrIcT` -> `200` (`matches=1`)
  - `GET /api/profiles/search?tag=north` -> `200` (`body=[]`)
  - `GET /api/profiles/search?tag=%20` -> `400`
  - `POST /api/listings` (`Leaking kitchen tap`) -> `201` (`id=1`, `ownerId=1`, DTO fields verified)
  - `POST /api/listings` unknown owner (`999999`) -> `404`
  - `POST /api/listings` invalid input -> `400`
  - `GET /api/listings` -> `200`, `GET /api/listings/1` -> `200`, `GET /api/listings/999999` -> `404`
  - `GET /api/listings/search?tag=PlUmBiNg` -> `200` (`matches=1`)
  - `GET /api/listings/search?tag=plumb` -> `200` (`body=[]`)
  - `GET /api/listings/by-owner/1` -> `200` (`matches=1`)
  - `GET /api/listings/by-owner/999999` -> `404`
  - `PATCH /api/profiles/1` single field -> `200` (other fields preserved); `{"name":null}` -> `400`
  - `PUT /api/profiles/1` full replace -> `200` (`id=1` preserved)
  - `PATCH /api/listings/1` single field -> `200` (other fields preserved); `{"ownerId":null}` -> `400`
  - `PUT /api/listings/1` full replace -> `200` (`id=1` preserved)
  - **Restart persistence (stopped JVM, started fresh process):**
    - `GET /api/profiles/1` -> `200` `{"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}`
    - `GET /api/listings/1` -> `200` `{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}`
    - `GET /api/listings/by-owner/1` -> `200` `[{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}]`
