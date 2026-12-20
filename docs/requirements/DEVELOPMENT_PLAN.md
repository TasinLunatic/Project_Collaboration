# Development Plan
## Project Collaboration & Progress Kanban System (Topic 4)

Student: Tasin Rahman · Date: 2026-12-20

This plan maps the course's mandatory 10-day milestone structure onto concrete build stages. Each stage ends with a build/test gate and a suggested Git commit message. The instructor's Day 6 change request will be inserted when announced (impact analysis → DB → backend → frontend → regression tests).

---

## Stage 1 — Requirements & Design (course Days 1–2) ✅ DONE 2026-12-20
- Requirements, scope, roles, permission matrix, feature checklist.
- ER diagram, task-status flow, membership workflow, permission pipeline, wireframes.
- `database/schema.sql`, `database/sample_data.sql`.
- **Gate:** documents reviewed. **Commit:** `docs: define project scope, requirements and development plan` / `docs: add ER diagram, workflow diagrams and database design`

## Stage 2 — Backend foundation & Authentication (course Day 3)
- Files: `backend/pom.xml`, `application.yml`, `.env.example.properties`, entities, repositories, `security/` (JwtService, JwtAuthenticationFilter, SecurityConfig, JSON 401/403 handlers), `config/` (CORS, OpenAPI), `dto/` (auth/request/response), `service/AuthService`, `controller/AuthController`, `exception/GlobalExceptionHandler`.
- **Gate:** `mvn -f backend/pom.xml test` green (register/duplicate/login/invalid-password/unauthorized tests on H2).
- **Commit:** `feat(auth): implement user registration and login with JWT`

## Stage 3 — Projects & Team management (course Day 4)
- Project CRUD (leader-only mutations), membership endpoints, last-leader protection, role transfer, user search.
- **Gate:** project/membership tests green. **Commit:** `feat(projects): implement project and team management`

## Stage 4 — Tasks & Kanban API (course Day 5, MVP backend)
- Task CRUD, assignment rules, status endpoint with role rules, overdue computation, filters/sorting.
- **Gate:** task + overdue (4-case) tests green. **Commit:** `feat(tasks): implement task management and kanban status workflow`

## Stage 5 — Frontend foundation + Projects + Kanban UI (course Days 5–6)
- Scaffold, auth pages/store, layout, router guards, dashboard, projects, team, Kanban with vuedraggable.
- **Gate:** `npm run build` passes, Vitest tests pass, manual MVP walkthrough (login → project → members → tasks → board → status change persists).
- **Commit:** `feat(frontend): build auth, project and kanban interfaces`

## Stage 6 — Documents, Feedback, Analytics (course Day 7)
- Upload/download/delete with validation, advisor feedback, statistics endpoints, ECharts pages.
- **Gate:** document/feedback/analytics tests green. **Commit:** `feat(documents): add document archiving, advisor feedback and ECharts analytics`

## Stage 7 — Change request (course Day 6, applied when announced)
- Impact analysis document, DB/backend/frontend updates, regression tests. No breakage of existing features.
- **Commit:** `feat(change-request): implement instructor requirement changes` + `test: add regression tests`

## Stage 8 — MySQL verification & peer testing (course Day 8)
- Real MySQL 8 run with schema + sample data; 3-role end-to-end verification.
- Peer-test bug template available for classmates' GitHub Issues; fix real reported issues.
- **Commit:** `test(peer): document peer testing issues and fixes`

## Stage 9 — Bug fixing & final verification (course Day 9)
- Fix all findings, full regression, README, test report, API documentation.
- **Commit:** `fix: resolve verified issues` / `test: complete regression and permission tests` / `docs: finalize README and test report`

## Stage 10 — Defense preparation (course Day 10)
- `AI_USAGE_LOG.md`, `FINAL_DEFENSE_PREPARATION.md`, demo + code walkthrough scripts, slides outline.
- **Commit:** `docs: prepare final defense materials`

---

## Build & test gates (run after every stage)

| Gate | Command |
|---|---|
| Backend tests | `mvn -f backend/pom.xml test` |
| Backend package | `mvn -f backend/pom.xml -DskipTests package` |
| Frontend tests | `npm --prefix frontend test` (Vitest) |
| Frontend build | `npm --prefix frontend run build` |
| MySQL init | run `database/schema.sql` then `database/sample_data.sql` (Workbench or CLI) |

## Risk register
| # | Risk | Mitigation |
|---|---|---|
| R1 | MySQL root credentials unknown to the AI dev loop | Automated tests on H2 (MySQL mode); user runs SQL scripts; full MySQL verification in Stage 8 |
| R2 | First Maven/npm downloads require network | Pin known-good dependency versions; verify early in Stage 2 |
| R3 | Drag-and-drop lib compatibility with Vue 3 | Use vuedraggable@4 (SortableJS wrapper), pinned |
| R4 | Windows file-path issues for uploads | `java.nio.file` + configurable relative storage path, no absolute user paths |
| R5 | Day 6 change request scope unknown | Isolate validation/DTO/service layers; keep schema migrations documented |
| R6 | Frontend/backend mismatch during development | Contract-first API docs (Swagger) and shared status/payload enums documented in DESIGN.md |
