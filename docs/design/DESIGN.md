# System Design
## Project Collaboration & Progress Kanban System (Topic 4)

Student: Tasin Rahman · Date: 2026-12-20 · Status: v1.0

---

## 1. System Architecture

Clean three-layer architecture (Spring Boot monolith + SPA frontend):

```
┌─────────────────────────────┐        ┌──────────────────────────────────┐        ┌─────────────────────────┐
│  Presentation Layer         │  REST  │  Application Layer               │  JPA   │  Data Layer             │
│  Vue 3 + Vite + Pinia       │ ─────► │  Spring Boot 3 / Java 21         │ ─────► │  MySQL 8                │
│  Element Plus + ECharts     │  JSON  │  Controller → Service → Repo     │  SQL   │  + local filesystem     │
│  Axios + JWT (Authorization │ ◄───── │  Security filter / DTOs /        │ ◄───── │    (backend/uploads/)   │
│  header)                    │  /api  │  @RestControllerAdvice           │        │                         │
└─────────────────────────────┘        └──────────────────────────────────┘        └─────────────────────────┘
```

Backend package layout (`com.projectkanban`): `config` (CORS, OpenAPI, JPA) · `controller` · `service` · `repository` · `entity` · `dto` · `mapper` · `security` · `exception` · `validation` · `util`.

Separation of concerns: controllers handle HTTP and delegate; services implement business rules, transactions and authorization checks; repositories are data access; entities are persistence; DTOs are the API contract (entities are never serialized to clients); mappers convert entity ↔ DTO.

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Vue 3 (Composition API), Vite, Vue Router, Pinia, Element Plus, Apache ECharts, Axios, vuedraggable (SortableJS for Kanban drag-and-drop) |
| Backend | Java 21, Spring Boot 3.5.x, Maven, Spring Web, Spring Data JPA/Hibernate, Spring Security, JWT (jjwt 0.12), Bean Validation, Lombok, springdoc OpenAPI |
| Database | MySQL 8.x (utf8mb4, InnoDB, FKs, indexes) |
| Storage | Local filesystem (`backend/uploads/`, outside static/public resources) |
| Testing | JUnit 5, Spring Boot Test, Mockito, H2 (MySQL mode) · Vitest + Vue Test Utils |

## 3. Database Design

### 3.1 ER Diagram

```mermaid
erDiagram
    USERS ||--o{ PROJECT_MEMBERS : "participates via"
    PROJECTS ||--o{ PROJECT_MEMBERS : "has team of"
    USERS ||--o{ PROJECTS : "creates"
    PROJECTS ||--o{ TASKS : "contains"
    USERS ||--o{ TASKS : "created_by"
    USERS |o--o{ TASKS : "assigned_to"
    PROJECTS ||--o{ DOCUMENTS : "archives"
    USERS ||--o{ DOCUMENTS : "uploads"
    DOCUMENTS ||--o{ DOCUMENT_FEEDBACK : "receives"
    USERS ||--o{ DOCUMENT_FEEDBACK : "advisor writes"
    PROJECTS ||--o{ DOCUMENT_FEEDBACK : "scoped by"

    USERS {
        bigint id PK
        varchar full_name
        varchar username UK
        varchar email UK
        varchar password_hash
        datetime created_at
        datetime updated_at
    }
    PROJECTS {
        bigint id PK
        varchar name
        text description
        date start_date
        date deadline
        enum status "ACTIVE|COMPLETED|ARCHIVED"
        varchar category
        bigint created_by FK
        datetime created_at
        datetime updated_at
    }
    PROJECT_MEMBERS {
        bigint id PK
        bigint project_id FK
        bigint user_id FK
        enum role "TEAM_LEADER|MEMBER|FACULTY_ADVISOR"
        datetime joined_at
    }
    TASKS {
        bigint id PK
        bigint project_id FK
        varchar title
        text description
        bigint assigned_to FK "nullable"
        bigint created_by FK
        date start_date
        date due_date
        enum status "TODO|IN_PROGRESS|COMPLETED"
        enum priority "LOW|MEDIUM|HIGH|URGENT"
        datetime created_at
        datetime updated_at
    }
    DOCUMENTS {
        bigint id PK
        bigint project_id FK
        bigint uploaded_by FK
        varchar original_filename
        varchar stored_filename UK
        varchar storage_path
        enum category
        varchar file_extension
        bigint file_size
        varchar description
        datetime uploaded_at
    }
    DOCUMENT_FEEDBACK {
        bigint id PK
        bigint document_id FK
        bigint advisor_id FK
        bigint project_id FK
        text comment
        datetime created_at
    }
```

### 3.2 Table explanations

| Table | Purpose | Key relationships |
|---|---|---|
| `users` | System accounts; no global role (roles are project-level) | Parent of memberships, tasks (creator/assignee), documents |
| `projects` | A team's project with lifecycle status | Created by a user; has members, tasks, documents |
| `project_members` | Join table implementing **project-level roles**; UNIQUE(`project_id`,`user_id`) prevents duplicates | Enables one user to hold different roles in different projects |
| `tasks` | Kanban cards; status is one of the 3 workflow states | Belongs to one project; assigned to a project member; overdue is *computed*, never stored |
| `documents` | Metadata for archived files; physical bytes live on the filesystem under a server-generated name | Belongs to one project; receives advisor feedback |
| `document_feedback` | Advisor review comments on a document | Belongs to a document (and redundantly scoped to its project for fast authorization) |

### 3.3 Constraints, indexes, deletion rules

- **Indexes:** all FK columns; `tasks(project_id, status)`, `tasks(assigned_to)`, `tasks(due_date)`, `documents(project_id)`, `document_feedback(document_id)`.
- **Uniques:** `users.username`, `users.email`, `project_members(project_id,user_id)`, `documents.stored_filename`.
- **CHECKs:** `projects.deadline >= start_date`; `tasks.due_date >= start_date` (when both present).
- **Deletion rules:** `projects → project_members/tasks/documents/document_feedback` CASCADE; `documents → document_feedback` CASCADE; `tasks.assigned_to → users` SET NULL; audit columns (`created_by`, `uploaded_by`, `advisor_id`) RESTRICT. Project deletion also removes physical files in the same transaction.
- **Design decision — overdue:** computed with `due_date < CURRENT_DATE AND status <> 'COMPLETED'`, both in SQL (dashboard counts) and in the service (per-task flag + days overdue). Storing it would duplicate derivable data and risk staleness.
- **Design decision — leader rule:** "a project must keep a Team Leader" is enforced in the service layer (transfer = promote a member to TEAM_LEADER first). A DB trigger would be harder to maintain and to explain.

## 4. Core Workflows

### 4.1 Task status flow + overdue

```mermaid
flowchart LR
    A[To Do] -->|member/leader moves card| B[In Progress]
    B -->|member/leader moves card| C[Completed]
    B --> A
    C --> B
    X{due_date < today<br/>AND status != COMPLETED} -->|true| O[OVERDUE badge<br/>computed dynamically]
    X -->|false| N[No badge]
    C -.->|completing an overdue task<br/>clears the flag automatically| N
```

Rules: Member may only move **their own assigned** cards; Team Leader may move any card in their project; Advisor is read-only. Every move is an immediate `PATCH /api/v1/tasks/{id}/status` — persisted in MySQL, never browser-memory only.

### 4.2 Project membership workflow

```mermaid
flowchart TD
    R[Registered user] -->|leader adds by username/email| M{Membership exists?}
    M -->|no| C[Create project_members row<br/>role: MEMBER or FACULTY_ADVISOR]
    M -->|yes| E[409 duplicate rejected]
    C --> T{Leader promotes member?}
    T -->|yes, promote to TEAM_LEADER| P[Role updated - leadership transfer]
    T -->|leader removes/demotes someone| L{Only remaining leader?}
    L -->|yes| F[409 rejected - transfer leadership first]
    L -->|no| D[Membership removed / role changed]
```

### 4.3 Authorization pipeline (every protected endpoint)

```mermaid
flowchart TD
    Q[HTTP request /api/v1/**] --> J{JWT valid?}
    J -->|no| U[401 JSON]
    J -->|yes| S[Principal loaded from DB]
    S --> G{Endpoint permission rule}
    G --> P{User participates<br/>in target project?}
    P -->|no| N[404 - resource hidden<br/>no existence leak]
    P -->|yes| R{Role permits action?}
    R -->|no| F[403 JSON]
    R -->|yes| O[Service executes business logic]
    O --> V{Input valid?} -->|no| B[400 JSON with field messages]
    V -->|yes| X[200/201/204 JSON]
```

Five checks per endpoint: authenticated → project membership → role → resource belongs to project → resource-level permission (e.g., member may only move own tasks). Unknown or other-user resources return **404**, denied actions return **403**.

## 5. Role & Permission Matrix

See [`../requirements/REQUIREMENTS.md#7-permission-matrix`](../requirements/REQUIREMENTS.md#7-permission-matrix).

Enforcement points: `JwtAuthenticationFilter` (authentication) → `@PreAuthorize` + `PermissionService` (authorization, SpEL with path variables) → service-layer guards (resource-level rules such as "assignee must be a project member", "advisor cannot modify tasks", "last leader cannot be removed").

## 6. API Design Overview

Prefix: `/api/v1`. All bodies are JSON DTOs; multipart only for document upload. Consistent error envelope: `{ "timestamp", "status", "error", "message", "path", "fieldErrors": [ { "field", "message" } ] }`.

| Group | Endpoints | Allowed roles |
|---|---|---|
| Auth | `POST /auth/register` · `POST /auth/login` · `POST /auth/logout` · `GET /auth/me` | Public (register/login) / authenticated |
| Profile | `GET /users/me` · `PUT /users/me` · `PUT /users/me/password` · `GET /users/search?q=` | Authenticated |
| Projects | `POST /projects` · `GET /projects` · `GET/PUT/DELETE /projects/{id}` | Leader (mutations) / participants (reads) |
| Members | `GET /projects/{id}/members` · `POST /projects/{id}/members` · `PUT/DELETE /projects/{id}/members/{membershipId}` | Leader (mutations) / participants (reads) |
| Tasks | `POST /projects/{id}/tasks` · `GET /projects/{id}/tasks` · `GET/PUT/DELETE /tasks/{id}` · `PATCH /tasks/{id}/status` | Leader (mutations) / members (own status) / participants (reads) |
| Documents | `POST /projects/{id}/documents` (multipart) · `GET /projects/{id}/documents` · `GET /documents/{id}` · `GET /documents/{id}/download` · `DELETE /documents/{id}` | Leader+Member (upload) / participants (read/download) / Leader (delete) |
| Feedback | `POST /documents/{id}/feedback` · `GET /documents/{id}/feedback` | Advisor of that project (POST) / participants (GET) |
| Statistics | `GET /projects/{id}/statistics` · `GET /projects/{id}/statistics/task-status` · `GET /projects/{id}/statistics/member-workload` · `GET /dashboard/statistics` | Participants (scoped to their projects) |

Full reference: Swagger UI (`/swagger-ui.html`) and [`../API_DOCUMENTATION.md`](../API_DOCUMENTATION.md) (generated in Stage 9).

## 7. Security Strategy

- **Passwords:** BCrypt (strength 10) via Spring Security `PasswordEncoder`. Hashes never leave the backend.
- **JWT:** HS256 via jjwt; claims: `sub` (user id), `username`, `iat`, `exp`. Expiry configurable (`JWT_EXPIRATION_MS`, default 24 h). Secret from environment (`JWT_SECRET`, ≥ 32 chars) — never in source, never in frontend. Filter validates signature/expiry and loads the fresh user from DB per request.
- **Token storage decision:** JWT is kept in `localStorage` and sent as `Authorization: Bearer`. Trade-off: XSS could read the token (mitigated by escaping, no third-party scripts, Vue's default escaping) but the app avoids CSRF-token complexity and works naturally across SPA reloads. The alternative (httpOnly cookie) protects against XSS theft but requires CSRF protection and a refresh/cookie flow; for this course-scale SPA the Bearer+localStorage approach is standard, simpler to explain, and documented here as a conscious choice.
- **Authorization:** project-membership based; every endpoint re-checks membership + role on the server. Hidden UI elements are not security.
- **CORS:** allow only the frontend origin (env-configured, dev default `http://localhost:5173`).
- **Files:** uploads stored outside any static resource dir under server-generated UUID names; extension whitelist + size cap; downloads stream through an authorized controller; path traversal impossible (no user-supplied paths); original filename returned only in the download header.
- **Errors:** `@RestControllerAdvice` → consistent JSON; no stack traces or SQL details in responses; 401/403/404 semantics per course requirements (unknown or foreign resources → 404).
- **Secrets:** DB credentials, JWT secret via environment variables / local `.env.properties` (gitignored); committed `.env.example.properties` documents required keys with safe defaults only for dev-friendly values that are not secrets.

## 8. UI Design

### 8.1 Design direction

Light SaaS theme: white cards on soft neutral background (`#f6f8fb`), dark navy text (`#1e293b`), single indigo-blue primary (`#2563eb`), subtle shadows, 10 px card radius, clean system font stack, Element Plus components used consistently, Lucide/Element Plus icons only (no emoji navigation), restrained motion. Charts use one consistent categorical palette.

### 8.2 Layout & navigation

Sidebar (Dashboard, My Projects, Analytics, Profile) + top bar (breadcrumb, project status pill, user dropdown with logout) + content area. Sidebar items are shown based on the current user's data (e.g., Analytics is always visible but always scoped server-side). Project-scoped pages (Overview/Kanban/Team/Documents/Analytics) live under `My Projects → Project detail` as tabs — this keeps the global navigation simple and per-project data isolated. Mobile: collapsible drawer sidebar; Kanban scrolls horizontally.

### 8.3 Pages

Public: Login, Register, Unauthorized (403), Not Found (404).
Authenticated: Dashboard (stat cards: projects, tasks, completed/in-progress/to-do/overdue, completion % + status doughnut + workload bars) · Project List (cards + create) · Project Create/Edit (form) · Project Details (tabs: Overview · Kanban · Team · Documents · Analytics) · Kanban Board (3 columns, drag-and-drop, filters, overdue badges, task dialogs) · Task create/edit dialogs · Document Center (upload, category filter, table) · Document Details (metadata + feedback thread) · Analytics (charts + workload table) · Profile (edit profile + change password).

### 8.4 Wireframes (sketch level)

```
┌──────────┬──────────────────────────────────────────────┐
│ LOGO     │ Breadcrumb: My Projects / Project X / Kanban │
│ Dashboard│ ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐  │
│ Projects │ │StatCard│ │StatCard│ │StatCard│ │StatCard│  │
│ Analytics│ └────────┘ └────────┘ └────────┘ └────────┘  │
│ Profile  │ ┌──────────────────┐ ┌────────────────────┐  │
│          │ │ Status doughnut  │ │ Workload bars      │  │
│          │ └──────────────────┘ └────────────────────┘  │
└──────────┴──────────────────────────────────────────────┘

Kanban board (per project):
┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐
│ TO DO      (3)  │ │ IN PROGRESS (2) │ │ COMPLETED   (4) │
│ ┌─────────────┐ │ │ ┌─────────────┐ │ │ ┌─────────────┐ │
│ │ Title       │ │ │ │ Title       │ │ │ │ Title  ✓    │ │
│ │ [HIGH] [⌛2d]│ │ │ │ [URGENT]    │ │ │ │ member      │ │
│ │ member      │ │ │ │ member      │ │ │ └─────────────┘ │
│ └─────────────┘ │ │ └─────────────┘ │ └─────────────────┘
└─────────────────┘ └─────────────────┘
```

### 8.5 UI states (every major page)

Loading skeletons · empty states with helpful text/actions · API error banners · 403 page · success notifications (`ElMessage`) · form validation messages · `ElMessageBox` confirmations before every destructive action.

## 9. Key Decisions Log

| # | Decision | Rationale |
|---|---|---|
| D1 | Overdue = computed flag (SQL + service), no DB column | Requirement says "calculated flag"; avoids stale derived data |
| D2 | Roles via `project_members` only | Requirement; supports multi-project, multi-role users |
| D3 | vuedraggable (SortableJS) for drag-and-drop | De-facto standard Vue 3 wrapper; reliable, small, explainable |
| D4 | H2 (MySQL mode) for automated tests; real MySQL 8 for verification | MySQL credentials are the student's; H2 keeps CI/offline tests green; full MySQL pass is a Stage 8 gate |
| D5 | Hand-written entity↔DTO mappers (no MapStruct) | Fewer build steps, easier to explain during defense |
| D6 | JWT in localStorage + Bearer header | Standard SPA pattern; trade-offs documented in §7 |
| D7 | Global sidebar (Dashboard/Projects/Analytics/Profile) + per-project tabs | Matches suggested navigation while keeping per-project data isolated |
| D8 | Documents deletable by Team Leader only | Prompt's member permissions do not include document deletion |
| D9 | Unknown/foreign resources return 404 | Course requirement: avoid leaking other users' projects |
| D10 | `.env.properties` + `spring.config.import` for local secrets | Simple, works on Windows without extra tooling; example file committed |
