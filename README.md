# Home Repair Service Hub (Lab 02)

Spring Boot REST API with PostgreSQL persistence for managing `CustomerProfile` and `RepairRequest` records.

## Setup & Database

1. Ensure PostgreSQL is running locally on port `5432` and create the database:
   ```sql
   CREATE DATABASE homerepairhub;
   ```
2. Configure credentials in `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/homerepairhub
   spring.datasource.username=postgres
   spring.datasource.password=<your-password>
   spring.jpa.hibernate.ddl-auto=update
   ```
3. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
   Hibernate creates `customer_profiles`, `customer_profile_tags`, `repair_requests`, and `repair_request_tags`.

## DTO Decisions

- Separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` Java records are used for both `CustomerProfile` and `RepairRequest` in `edu.sst.homerepairservicehub.dto`.
- Entities remain inside the persistence and service layers; controllers accept request DTOs and return response DTOs.
- **PUT (`ReplaceRequest`)**: Replaces the full editable state (`name`, `email`, `description`, `tags` on profiles; `title`, `description`, `tags`, `ownerId` on listings). If `tags` is `null`, it is replaced with an empty set.
- **PATCH (`PatchRequest`) & Explicit `null` Handling**: Only non-null fields are applied. Both omitted fields and explicit `null` values in JSON deserialize to `null` and are ignored, preserving the existing database values. Non-null blank strings (e.g. `"name": " "`) or blank tags return `400 Bad Request`.
- **Uniqueness & Ownership**: Duplicate contact emails (case-insensitive) return `409 Conflict`. Missing records or owners return `404 Not Found`.

## Endpoints

A Postman v2.1 collection is included in [`postman_collection.json`](postman_collection.json).

### Customer Profiles (`/api/profiles`)

| Method | Path | Description | Status |
|---|---|---|---|
| `POST` | `/api/profiles` | Create profile | `201`, `400`, `409` |
| `GET` | `/api/profiles` | List all profiles | `200` |
| `GET` | `/api/profiles/{id}` | Get profile by ID | `200`, `404` |
| `PUT` | `/api/profiles/{id}` | Replace profile | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | Partial update | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | Search by tag (case-insensitive) | `200`, `400` |

**Example Create (`POST /api/profiles`)**
```json
{
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"]
}
```

### Repair Requests (`/api/listings`)

| Method | Path | Description | Status |
|---|---|---|---|
| `POST` | `/api/listings` | Create listing | `201`, `400`, `404` |
| `GET` | `/api/listings` | List all listings | `200` |
| `GET` | `/api/listings/{id}` | Get listing by ID | `200`, `404` |
| `PUT` | `/api/listings/{id}` | Replace listing | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | Partial update | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | Search by tag (case-insensitive) | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | List by owner | `200`, `404` |

**Example Create (`POST /api/listings`)**
```json
{
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "ownerId": 1
}
```

## Verification Results

Verified against live PostgreSQL (`homerepairhub`):
- `./mvnw test`: `1/1` passed (`HomeRepairServiceHubApplicationTests`).
- **Create / Read / List**: `POST /api/profiles` (`201`) and `POST /api/listings` (`201`); `GET` endpoints returned DTO JSON payloads.
- **PUT & PATCH**: `PUT` updated full editable state (`200`); `PATCH` with one updated field and explicit `null` on another field (`{"description":"Patched District","name":null}` and `{"title":"Leaking sink tap","description":null}`) returned `200` and preserved the `null` fields' existing values.
- **Tag Search**: Mixed-case queries (`?tag=NORTH-DISTRICT`, `?tag=PlUmBiNg`) returned `200` with distinct matching records; non-matching tag returned `200 []`.
- **Owner Lookup**: Existing owner returned `200` with owned listings; unknown owner (`999999`) returned `404`.
- **Errors**: Duplicate email returned `409`; invalid input returned `400`; missing profile/listing/owner IDs returned `404`.
- **Restart Persistence**: Confirmed records persisted across application restart via `GET /api/profiles/1` and `GET /api/listings/1`.
