# DevConnect API (Lab 01 — Group A)

Spring Boot REST API for the **DevConnect** platform (**Developer** and **Project** modules), built from the Group A starter (`ayushsharmasst/DevConnect-2`) with DTO boundaries, service-layer mapping, JPA relationships, and PostgreSQL persistence.

---

## Group & Repository Information

- **Group:** Group A
- **Starter Repository:** `https://github.com/ayushsharmasst/DevConnect-2`
- **Completed Repository:** `https://github.com/PrathamSurana/DevConnect-2`

---

## Local Setup & Database Instructions

### Prerequisites
- Java 17+
- PostgreSQL 17 (running on `localhost:5432`)
- Maven (via included `./mvnw` wrapper)

### 1. Create the PostgreSQL Role & Database
```sql
CREATE ROLE devconnect_a WITH LOGIN PASSWORD '<your-local-password>';
CREATE DATABASE devconnecta OWNER devconnect_a;
```

### 2. Configure Environment Variables (No Hardcoded Credentials)
`src/main/resources/application.properties` reads datasource settings from environment variables:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnecta`)
- `DB_USERNAME` (default: `devconnect_a`)
- `DB_PASSWORD` (no default password stored in repository)

Run the application with:
```bash
DB_PASSWORD=<your-local-password> ./mvnw spring-boot:run
```

On startup, `SkillDataInitializer` idempotently seeds baseline skills (`Java`, `Spring Boot`, `PostgreSQL`, `React`, `TypeScript`, `Python`, `Docker`, `Kubernetes`) if missing.

---

## API Endpoints

### Health & Skills
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Basic health check | `200` |
| `GET` | `/api/v1/status` | Application status & timestamp | `200` |
| `GET` | `/api/v1/skills` | List available skills and IDs | `200` |

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/developers` | Create a new developer | `201`, `400`, `404` (skill ID), `409` (duplicate email/phone) |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update (replaces all mutable fields) | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update (omitted/null fields unchanged) | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill=...&name=...` | Case-insensitive skill search (optional `name` filter) | `200`, `400` (blank skill) |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/projects` | Create a new project | `201`, `400`, `404` (owner/skill/member), `409` (duplicate title for owner or duplicate member) |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update (replaces all mutable fields) | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update (omitted/null fields unchanged) | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill=...` | Case-insensitive tech-stack skill search | `200`, `400` (blank skill) |
| `GET` | `/api/v1/projects/developers/{id}` | List projects owned by or enrolled in by developer | `200`, `404` (unknown developer ID) |

---

## Request / Response DTO Contracts

### Developer DTOs
- **Create (`CreateDeveloperRequestDTO`) / Full Update (`UpdateDeveloperRequestDTO`):**
  - `name` (String, required)
  - `email` (String, required, unique)
  - `phoneNumber` (String, required, E.164 format, unique)
  - `bio` (String, required)
  - `yearsOfExperience` (Double, required, 0–60)
  - `githubUrl` (String, optional URL; cleared on `PUT` if omitted/null)
  - `linkedInUrl` (String, optional URL; cleared on `PUT` if omitted/null)
  - `skillIds` (`List<Long>`, optional skill IDs; cleared on `PUT` if omitted/null)
- **Partial Update (`PatchDeveloperRequestDTO`):**
  - All fields above are optional.
  - **Null / omitted handling:** Any field omitted or explicitly `null` leaves the existing value unchanged. Passing an empty list `[]` for `skillIds` clears existing skills; omitting or passing `null` preserves existing skills.
- **Response (`DeveloperResponseDTO`):**
  - `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `activeProjectCount` (`int`), `createdAt`, `updatedAt`.

### Project DTOs
- **Create (`CreateProjectRequestDTO`) / Full Update (`UpdateProjectRequestDTO`):**
  - `projectTitle` (String, required; unique per owner)
  - `description` (String, required)
  - `ownerId` (`Long`, required; resolved via `DeveloperRepository`)
  - `githubUrl` (String, optional URL; cleared on `PUT` if omitted/null)
  - `techStackIds` (`List<Long>`, optional skill IDs; cleared on `PUT` if omitted/null)
  - `members` (`List<ProjectMemberRequestDTO>` with `developerId` and optional `role` defaulting to `CONTRIBUTOR`; cleared on `PUT` if omitted/null)
- **Partial Update (`PatchProjectRequestDTO`):**
  - All fields above are optional.
  - **Null / omitted handling:** Any field omitted or explicitly `null` leaves the existing value unchanged. Passing `[]` for `techStackIds` or `members` clears that collection; omitting or passing `null` preserves it.
- **Response (`ProjectResponseDTO`):**
  - `id`, `projectTitle`, `description`, `githubUrl`, `owner` (`DeveloperSummaryDTO`: `id`, `name`, `email`, `githubUrl`), `techStack` (`List<String>`), `members` (`List<ProjectMemberSummaryDTO>`: `developerId`, `developerName`, `role`, `joinedAt`), `createdAt`.
  - Generated IDs and `createdAt` timestamps remain server-controlled and preserved across `PUT`/`PATCH`.

---

## Postman Collection & Verification Checks

- Postman collection included at [`postman/DevConnect_Lab01.postman_collection.json`](postman/DevConnect_Lab01.postman_collection.json).
- Automated integration tests (`./mvnw test`) run against H2 in PostgreSQL mode (`DevConnectIntegrationTests` & `DevConnectApplicationTests`).
- Verified live against PostgreSQL 17 (`devconnecta` database):
  1. Created developers and projects (`201 Created`) and confirmed duplicate constraints return `409 Conflict` and unknown IDs return `404 Not Found`.
  2. Listed all records and retrieved records by ID (`200 OK`).
  3. Executed `PATCH` updates and verified untouched fields remained unchanged; executed `PUT` updates and verified full replacement while preserving `id` and `createdAt`.
  4. Executed matching and non-matching skill searches on both `/api/v1/developers/search` and `/api/v1/projects/search`, and retrieved projects by developer ID (`/api/v1/projects/developers/{id}`) covering both ownership and membership without duplicates.
  5. Restarted the Spring Boot application and verified all created/updated records persisted in PostgreSQL and matched the DTO contracts with no recursive entity graphs.
