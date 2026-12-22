# Final Defense Preparation
## Project Kanban — Project Collaboration & Progress Kanban System

Every answer below points at the **actual files and methods** in this repository — read them
before the defense. The final defense is 5–8 minutes: 3–5 min live demo + 2–3 min code
walkthrough and Q&A. The instructor may open random files and may ask you to make a small
live edit.

---

## A. Project overview

**What problem does the system solve?**
Student software teams coordinate work over chat and spreadsheets; nobody can see who is
doing what, what's late, or what the advisor has reviewed. This system centralizes
projects, Kanban tasks with automatic overdue detection, document archiving with advisor
feedback, and progress analytics — in one place.

**Why this topic?**
Topic 4 covers the everyday collaboration workflow of software teams (role-based
coordination, Kanban, documents, progress tracking) — it's realistic, has clear business
rules to implement, and maps naturally to a modern SaaS-style stack.

**Main features** — accounts + JWT · per-project roles (Team Leader / Member / Faculty
Advisor) · projects with lifecycle statuses · Kanban with drag-and-drop and computed
overdue flags · document upload/download with advisor feedback · live ECharts analytics ·
privacy controls, profile pictures, social sign-in hooks, light/dark premium UI.

---

## B. Architecture questions

**Why Spring Boot?**
Mature Java framework for REST APIs with Spring Security, JPA/Hibernate, validation and
transactions out of the box. The course mandates Java + Spring Boot. The layering
(controller → service → repository) keeps business rules testable — see
`backend/src/main/java/com/projectkanban/service/TaskService.java`.

**Why Vue 3?**
Component model fits a dashboard-heavy UI; Vue Router + Pinia give structure; the
Composition API makes logic reusable (`useTheme`, `avatarVersion`). The course mandates
Vue 3 + Element Plus + ECharts.

**Why MySQL?**
Relational data (users, projects, memberships, tasks, documents, feedback) with real
foreign keys and constraints. Our `database/schema.sql` even uses CHECK constraints that
caught a data bug during development.

**Why ECharts?**
Course-mandated. It renders the status doughnut (`TaskStatusDoughnut.vue`) and workload
bars (`MemberWorkloadBar.vue`) from live backend data, with tooltips, legends, and
theme-aware colors.

**How does the frontend talk to the backend?**
Axios with a base URL of `/api/v1`; in dev, Vite proxies `/api` and `/oauth2` to
`localhost:8080` (`frontend/vite.config.js`). Every request attaches
`Authorization: Bearer <JWT>` in an interceptor (`frontend/src/services/http.js`), which
also redirects to login on 401.

**What is the role of DTOs?**
They are the API contract. Entities are never serialized — e.g. `TaskResponse` adds the
computed `overdue`/`daysOverdue` fields and `DocumentResponse` deliberately excludes the
internal `storagePath`. Mappers like `TaskMapper.toResponse(...)` do the conversion.

**What is the purpose of the service layer?**
All business rules and authorization live there, inside transactions — e.g.
`TaskService.changeStatus` enforces "member may move only their own tasks" and
`ProjectMemberService` protects the last Team Leader. Controllers stay thin
(`controller/` files are mostly one-liners).

---

## C. Database questions

**Explain every table** — `database/schema.sql`:
- `users` — accounts; BCrypt `password_hash`; profile + privacy fields; **no global role**
- `projects` — name, dates, lifecycle status (ACTIVE/COMPLETED/ARCHIVED), category, creator
- `project_members` — the join table that **is** the role system; UNIQUE(project_id, user_id)
- `tasks` — Kanban cards; status/priority enums; overdue is **never stored**
- `documents` — metadata only; bytes live on disk under UUID names
- `document_feedback` — advisor comments; redundant `project_id` makes the advisor check one indexed lookup

**Primary keys** — surrogate `BIGINT AUTO_INCREMENT` ids on every table (stable, never
business data). **Foreign keys** — e.g. `tasks.project_id → projects.id ON DELETE CASCADE`,
`tasks.assigned_to → users.id ON DELETE SET NULL`, audit columns RESTRICT.

**Explain project membership** — a user can hold different roles in different projects:
in the sample data, `teamleader` is TEAM_LEADER of five projects and MEMBER of the Campus
Event app. The unique key prevents duplicates; the service prevents removing the last
leader (`ProjectMemberService.updateRole/remove` → 409 unless another leader exists).

**Projects ↔ tasks** — one-to-many via `tasks.project_id`. Deleting a project cascades
tasks (and documents, feedback, memberships); `ProjectService.delete` also removes the
physical files first.

**Document feedback relationships** — `document_feedback.document_id → documents.id`
(CASCADE), `advisor_id → users.id` (RESTRICT), and `project_id → projects.id` for fast
advisor authorization in `DocumentFeedbackService.add`.

---

## D. Security questions

**How does JWT authentication work?**
Login (`AuthService.login`) verifies credentials via the `AuthenticationManager`, then
`JwtService.generateToken` signs an HS256 token (subject = user id, 24 h expiry, secret
from the environment — the app **refuses to start without a ≥32-char secret**). Every
request passes through `JwtAuthenticationFilter`, which validates the signature, loads the
fresh user from the DB, and populates the SecurityContext. `SecurityConfig` keeps the API
stateless and locks CORS to the frontend origin.

**How are passwords stored?**
BCrypt via Spring's `PasswordEncoder` — only the hash is ever stored or returned
(`AuthService.register`, `UserService.changePassword`).

**How does project-level authorization work?**
`PermissionService` is the single gatekeeper: `requireParticipant` (404 for outsiders so
foreign projects stay invisible), `requireLeader`, `requireLeaderOrMember`,
`requireAdvisor`. Every service calls it with the *path-variable* resource id — frontend
route guards and hidden buttons are UX only.

**How do you prevent unauthorized document downloads?**
There is no public URL for files. `DocumentService.download` loads the document, calls
`requireParticipant(document.getProject().getId(), userId)`, then streams the file from
`FileStorageService` with the original filename in `Content-Disposition`. Storage names
are server-generated UUIDs — path traversal is impossible by construction.

**How do you prevent a Member from modifying another Member's task?**
`TaskService.changeStatus` loads the task, resolves the caller's membership via
`PermissionService`, and allows the move only if the caller is TEAM_LEADER **or** the
task's `assignedTo` is the caller — otherwise 403. Covered by test
`member_cannotUpdateAnotherMembersTaskStatus`.

---

## E. Business logic questions

**Explain the Kanban workflow.**
Three statuses — TODO → IN_PROGRESS → COMPLETED (`TaskStatus` enum). The board
(`KanbanBoard.vue`) renders three vuedraggable columns; every drop calls
`PATCH /tasks/{id}/status` and on failure the board re-syncs from the server — status
never lives only in browser memory.

**How does automatic overdue detection work?**
`OverdueCalculator.isOverdue` implements the single rule
`dueDate < today AND status != COMPLETED`. It's recomputed on every read (never stored),
and the same rule exists in SQL inside `TaskRepository.countOverdue`/`search` for
aggregates. Completing the task or extending the due date removes the flag automatically —
all four cases are covered by `TaskIntegrationTest` overdue tests.

**How is the completion percentage calculated?**
`TaskStatisticsHelper.compute` → `completed / total × 100`, rounded to 1 decimal,
zero-task safe (0.0). Counts come from the live `tasks` table — nothing is cached or
hardcoded.

**How is member workload calculated?**
`StatisticsService.workloadOf` groups the project's tasks by `assignedTo` and counts
completed / in-progress / todo / overdue per member (advisors excluded — they can't be
assigned tasks). Members without tasks appear with zeros so charts stay complete.

**How does advisor feedback work?**
`DocumentFeedbackService.add` calls `requireAdvisor(document.getProject().getId(), userId)`
— only the project's FACULTY_ADVISOR may post (403 for leaders/members, 404 for
outsiders). The thread is readable by all participants.

---

## F. Practical debugging questions

**How would you change a task validation rule?**
Open `backend/.../dto/task/TaskCreateRequest.java` (message + constraint), and the
business-level checks in `TaskService.validateDates` / `resolveAssignee`. Then update the
matching test in `TaskIntegrationTest` and run `mvn test`.

**How would you add a new task priority?**
1. Add the enum constant in `entity/TaskPriority.java` and the DB enum in `schema.sql`
   (+ migration for existing databases).
2. Add the label/colors in `frontend/src/utils/constants.js` (`PRIORITY_META`) and the
   option in `TaskFormDialog.vue` / board filter.
3. Re-run tests and the build.

**How would you modify a chart?**
`TaskStatusDoughnut.vue` / `MemberWorkloadBar.vue` set ECharts options in `render()`;
colors and ink come from `constants.js` (`TASK_STATUS_CHART_COLORS`, `CHART_THEME`).
Change the option object, save, and Vite hot-reloads it.

**How would you debug a 403 response?**
1. Reproduce in Swagger or the browser DevTools → Network (look at the JSON `message`).
2. Find the endpoint in the controller, then the service method.
3. Trace the `PermissionService` call — the 403 message names the required role.
4. Check the membership row in MySQL:
   `SELECT * FROM project_members WHERE project_id=? AND user_id=?;`

**How would you investigate a database error?**
Backend console shows the logged SQL (Hibernate `format_sql`); for constraint failures,
query the data directly in MySQL Workbench (e.g. duplicate `(project_id, user_id)`),
then fix the service check or the data. Never expose the stack trace to clients — the
global handler already does that (`GlobalExceptionHandler`).

---

## 🎬 Live demo script (3–5 minutes)

**1. Login & the app (30 s)** — open `http://localhost:3001`, log in as `teamleader /
Team@123`. Point out: sidebar (project shortcuts, profile section, collapse button),
Dashboard with real aggregates (7 projects, 48.4% completion, 2 overdue). Toggle dark mode.

**2. Projects (45 s)** — Projects page: status tabs (Started / On Hold / Completed),
search "library", switch grid ⇄ list, open *University Project Management System*.

**3. Kanban + overdue (60 s)** — open the Kanban tab. Point at "Testing and Bug Fixing"
with the overdue badge (N days). Drag it to Completed → badge disappears (live, persisted
— refresh to prove it). Drag it back. Mention filters and that members can only move their
own cards.

**4. Team & roles (45 s)** — Team tab: show the role dropdown and the email column
(privacy-aware). Explain the last-leader protection (try demoting yourself → 409 with a
friendly message).

**5. Documents & advisor feedback (60 s)** — upload `docs/samples/requirement-specification-sample.md`
as a document; open it; download it. Log out → log in as `advisor / Advisor@123` → open
the same document → post feedback. Log back in as teamleader and show the thread.

**6. Analytics (30 s)** — Analytics tab: doughnut, workload bars, workload table — all live.

**Edge cases to offer:** duplicate member add (409) · outsider sees nothing (log in as a
fresh account — empty dashboard) · advisor cannot upload (403 toast) · privacy toggle
hides the email.

## 💻 Code walkthrough script (2–3 minutes)

1. **The stack in one screen** — `backend/src/main/java/com/projectkanban` (controller /
   service / repository / security) and `frontend/src` (views / components / services).
2. **Auth in 3 files** — `SecurityConfig` (chain), `JwtAuthenticationFilter` (Bearer →
   SecurityContext), `JwtService` (sign/verify).
3. **One full vertical slice** — `TaskController.changeStatus` → `TaskService.changeStatus`
   (permission logic) → `TaskRepository` → MySQL; then `TaskCard.vue` → `KanbanBoard.onMove`
   → `task.service.js` on the frontend side.
4. **The overdue rule** — `OverdueCalculator` (Java) and the SQL twin in
   `TaskRepository.search` — show the four-case test in `TaskIntegrationTest`.
5. **One security highlight** — `DocumentService.download` + `FileStorageService` (UUID
   names, no public path) or the avatar privacy rule in `UserService.getAvatar`.
