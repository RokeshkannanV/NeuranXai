# Task Tracker

A small full-stack task tracker: Spring Boot (Java 17) REST API backed by MySQL, with a React (Vite) SPA frontend.

## Stack

- Backend: Spring Boot 3.2 / Java 17, Spring Data JPA, Bean Validation, Flyway migrations, springdoc-openapi
- Database: MySQL 8 (H2 in-memory for tests)
- Frontend: React 18 + Vite, axios
- Containerization: Docker Compose (MySQL + backend + frontend)

## Project structure

```
task-tracker/
  backend/        Spring Boot API
  frontend/       React SPA
  schema.sql      Copy of the Flyway migration, for quick reference
  docker-compose.yml
```

## Running locally

### Option A — Docker Compose (recommended)

Requires Docker and Docker Compose.

```bash
docker compose up --build
```

This starts:
- MySQL on `localhost:3306` (db `task_tracker`, user `root` / `root`)
- API on `http://localhost:8080`
- Frontend on `http://localhost:5173`

Flyway runs the migrations automatically on backend startup, including two seed projects.

### Option B — Run services individually

**1. Database**

Start a local MySQL instance and create a database, or run just the MySQL service from compose:

```bash
docker compose up mysql
```

**2. Backend**

```bash
cd backend
mvn spring-boot:run
```

Environment variables (defaults shown) — override as needed:

```
DB_HOST=localhost
DB_PORT=3306
DB_NAME=task_tracker
DB_USER=root
DB_PASSWORD=root
```

The API starts on `http://localhost:8080`. Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

**3. Frontend**

```bash
cd frontend
cp .env.example .env   # adjust VITE_API_BASE_URL if needed
npm install
npm run dev
```

Frontend runs on `http://localhost:5173`.

### Running backend tests

```bash
cd backend
mvn test
```

Tests run against an in-memory H2 database (schema generated from the JPA entities), so no MySQL instance is required for `mvn test`.

> Note on verification: this environment did not have outbound network access to Maven Central, so I could not execute `mvn test` here. I built and ran the frontend successfully (`npm install && npm run build` completed clean) and reviewed the backend code carefully by hand. The CI workflow (`.github/workflows/ci.yml`) will run `mvn clean verify` on every push/PR once pushed to GitHub, which is the actual proof of a working backend build — please check the Actions tab after pushing.

## Data model

Two related tables, with a foreign key from `tasks` to `projects`:

```sql
projects (id PK, name, description, created_at, updated_at)

tasks (
  id PK, title, description, status, priority, due_date,
  project_id FK -> projects(id),
  created_at, updated_at, version
)
```

See `schema.sql` (or `backend/src/main/resources/db/migration/V1__init.sql`, the actual Flyway migration used at runtime) for the full DDL, including:

- `idx_tasks_status_due_date` — composite index supporting the default list query (filter by status, sorted by due date)
- `idx_tasks_priority` — supports filtering by priority
- `idx_tasks_project_id` — supports the FK relationship and per-project lookups

`tasks.version` backs JPA optimistic locking (a `@Version` column), so concurrent edits to the same task are detected and rejected with `409 Conflict` instead of silently overwriting each other.

## API endpoints

### Tasks

| Method | Path | Description |
|---|---|---|
| GET | `/api/tasks` | List tasks. Query params: `status`, `priority`, `projectId`, `page` (default 0), `size` (default 10, max 100), `sortBy` (`dueDate`\|`createdAt`\|`priority`\|`title`\|`status`), `sortDir` (`asc`\|`desc`) |
| GET | `/api/tasks/{id}` | Get a single task |
| POST | `/api/tasks` | Create a task |
| PUT | `/api/tasks/{id}` | Replace a task's fields |
| PATCH | `/api/tasks/{id}/status` | Update only the status, e.g. `{"status": "done"}` — used by the "Complete" button |
| DELETE | `/api/tasks/{id}` | Delete a task |

Task JSON shape:

```json
{
  "title": "Write README",
  "description": "Document setup steps",
  "status": "TODO",
  "priority": "HIGH",
  "dueDate": "2026-07-04",
  "projectId": 1
}
```

### Projects

| Method | Path | Description |
|---|---|---|
| GET | `/api/projects` | List all projects |
| GET | `/api/projects/{id}` | Get a single project |
| POST | `/api/projects` | Create a project |
| PUT | `/api/projects/{id}` | Update a project |
| DELETE | `/api/projects/{id}` | Delete a project (rejected with `422` if it still has tasks) |

### Status codes used

- `200` — successful read/update
- `201` — resource created
- `204` — successful delete
- `400` — malformed request (failed Bean Validation, bad enum value, unreadable JSON)
- `404` — resource not found
- `422` — semantically invalid request (e.g. referencing a `projectId` that doesn't exist, deleting a project with tasks, invalid `sortBy`/pagination params)
- `409` — optimistic locking conflict
- `500` — unexpected server error

Error responses share one shape:

```json
{
  "timestamp": "2026-06-30T10:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": ["title: title is required"]
}
```

The frontend reads `details`/`message` from this shape and surfaces it in an error banner.

## Frontend

A single-page app with:
- A task list (table) showing title, project, status, priority, due date
- A create/edit form (re-used for both, switches mode based on whether a task is selected)
- Complete/Reopen, Edit, Delete actions per row
- Filter controls for status, priority, project, and sort field/direction, wired directly to the API's query params
- Pagination controls reflecting the API's page metadata

State is intentionally simple (component state + a small API client), no global state library — the app is small enough that it isn't needed.

## Design notes / trade-offs

- **Filtering & sorting in SQL**: implemented with a JPA `Specification` built from optional predicates, combined with Spring Data `Pageable`/`Sort`. This pushes filtering, sorting, and pagination down into the SQL query rather than doing it in memory. `sortBy` is restricted to an allow-list of columns to avoid arbitrary property/SQL injection through the sort parameter.
- **Migrations**: used Flyway instead of `ddl-auto=update` so the schema is explicit, versioned, and reviewable, and so the seed data and indexes are part of the same script reviewers can read in `schema.sql`.
- **Optimistic locking**: added a `version` column as a small bonus for safety, but didn't expose a full conflict-resolution UI — the API returns `409` and the frontend would need a "reload and retry" flow, which is the simplest production follow-up.
- **Validation in two layers**: Bean Validation annotations on the request DTOs catch malformed input (`400`), while business-rule checks (e.g. unknown `projectId`, deleting a project with tasks) live in the service layer and return `422`. Kept these separate so the meaning of the status code stays consistent.
- **No auth**: out of scope given the 4–6 hour budget. For production I'd add JWT-based auth (e.g. Spring Security + a `users` table, scoping tasks/projects per user or team) and CSRF/rate limiting on top.
- **Soft delete vs hard delete**: tasks/projects are hard-deleted. For production, especially for projects with history, I'd consider soft deletes (an `archived_at` column) so data isn't unrecoverable.
- **Testing scope**: tests cover the CRUD lifecycle, filtering/pagination, and the main validation/error paths (`TaskControllerIntegrationTest`), plus a focused unit test of `TaskService`'s business rules with mocked repositories (`TaskServiceTest`). I didn't write frontend tests given the time budget — Cypress/RTL coverage of the list/filter/form flows would be the next addition.
- **What I'd add for production**: authentication & authorization, soft deletes, audit logging, structured logging + tracing, rate limiting, full OpenAPI-generated client for the frontend (currently hand-written), optimistic-UI conflict handling, and end-to-end tests in CI.

## AI assistant usage

This project was built with assistance from Claude (Anthropic). Specifically, Claude was used to:
- Scaffold the Spring Boot project structure (entities, repositories, services, controllers, DTOs, exception handling)
- Write the Flyway migration / schema, including the indexing notes
- Generate the React components and API client
- Write the backend unit/integration tests
- Draft this README

All generated code was reviewed and adjusted by hand; the frontend build was verified locally (`npm install && npm run build`). The backend could not be compiled/tested in the authoring sandbox due to no network access to Maven Central, so please rely on the GitHub Actions workflow (`mvn clean verify`) as the build/test proof once pushed — and flag anything that doesn't compile so it can be fixed.
