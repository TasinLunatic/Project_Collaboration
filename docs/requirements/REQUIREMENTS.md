# Requirements Specification
## Project Collaboration & Progress Kanban System (Topic 4)

| | |
|---|---|
| Course | Software Project Training — 10-Day Intensive Individual Project |
| Topic | Topic 4: Project Collaboration & Progress Kanban System (Intermediate) |
| Student | Tasin Rahman |
| Date | 2026-12-20 |
| Status | Approved baseline (v1.0) |

---

## 1. Project Objectives

Build a modern web-based collaboration platform for software project teams that supports:

- Multiple projects with project-level roles (**Team Leader**, **Member**, **Faculty Advisor**).
- Task management on a Kanban board (To Do → In Progress → Completed) with automatic **Overdue** detection.
- Project document archiving with secure upload/download and faculty advisor review feedback.
- Progress statistics and ECharts visualizations (completion rate, status distribution, member workload).

The result must be a **fully functional, secure, responsive, reproducible** SaaS-style application — not a prototype or a collection of mock pages.

## 2. Scope

### In scope
- Authentication and account management (registration, login, JWT, profile, password change).
- Project creation/editing/deletion, project status lifecycle, team (membership) management.
- Task CRUD, assignment, Kanban status workflow, filters/sorting, automatic overdue calculation.
- Document upload/download with categories, size/type validation, advisor feedback comments.
- Statistics dashboards (per project and global) with Apache ECharts.
- Database schema + sample data SQL, automated tests, full documentation set.

### Out of scope (explicitly excluded by course documents)
- Online document preview and real-time collaborative editing.
- Messaging/chat systems.
- Real payments, external SaaS integrations (no Firebase/Supabase/MongoDB/Node backend).
- Microservices — this is a maintainable Spring Boot monolith.
- Native mobile apps (responsive web only).

## 3. User Roles

Roles are **project-level**, stored through the `project_members` relationship — never as a global column on `users`. A user can be a Team Leader in one project, a Member in another, and a Faculty Advisor across several.

| Role | Responsibility | Summary |
|---|---|---|
| **TEAM_LEADER** | Manages their project | Create/edit/delete own projects, manage members & roles, assign advisors, full task control, view progress & statistics |
| **MEMBER** | Collaborates on assigned projects | View project/board/tasks/stats, change status of *own assigned* tasks only, upload/download documents, edit own profile |
| **FACULTY_ADVISOR** | Supervises assigned projects | View all tasks/progress/stats of advised projects, download/review documents, leave feedback comments |

New registered users have **no project privileges** until a Team Leader adds them to a project. Registration never offers a role selection.

## 4. Functional Requirements

### FR-1 Authentication & Account Management
- **FR-1.1** Register with full name, username, email, password, confirm password.
  - Username unique; email unique; email format validated; password policy: ≥ 8 characters, at least one uppercase, one lowercase, one digit.
  - Duplicate registration rejected with HTTP 409 and a meaningful message.
- **FR-1.2** Login with username/email + password → JWT + basic user info. Wrong credentials → 401.
- **FR-1.3** Logout endpoint (stateless JWT: client discards the token; endpoint returns success).
- **FR-1.4** Current-user endpoint (`GET /auth/me`).
- **FR-1.5** View and edit own profile (full name, email — email must remain unique).
- **FR-1.6** Change own password (current password verified; new password validated; confirm match).
- **FR-1.7** Passwords are BCrypt-hashed. Hashes are never returned in any API response.

### FR-2 Project Management
- **FR-2.1** Team Leader creates a project: name, description, start date, deadline, status, optional category, optional faculty advisor assignment. The creator automatically becomes TEAM_LEADER of the project.
- **FR-2.2** Project statuses: `ACTIVE`, `COMPLETED`, `ARCHIVED` (separate from task statuses).
- **FR-2.3** Any participant lists and views the projects they participate in (any role).
- **FR-2.4** Project details page shows: name, description, leader, advisor, member list, start date, deadline, status, overall progress, total/completed/pending/overdue task counts.
- **FR-2.5** Only the project's Team Leader can edit or delete it. Validation: name non-blank, deadline ≥ start date.
- **FR-2.6** Deleting a project removes memberships, tasks, documents (including physical files) and feedback in one transaction — no orphaned records.

### FR-3 Team Management
- **FR-3.1** Team Leader adds existing registered users (found by username or email) with role `MEMBER` or `FACULTY_ADVISOR`.
- **FR-3.2** Duplicate membership in the same project → 409. Unknown user → 404.
- **FR-3.3** Team Leader can change a membership's role (e.g., promote a Member to TEAM_LEADER — this is the leadership transfer mechanism) and remove members.
- **FR-3.4** A project can never lose its only TEAM_LEADER through removal or demotion; a transfer (promote another member first) is required.
- **FR-3.5** Membership changes are leader-only and enforced on the backend.

### FR-4 Tasks & Kanban Board
- **FR-4.1** Task fields: title, description, project, assigned member (nullable = unassigned), creator, start date, due date, status, priority (`LOW|MEDIUM|HIGH|URGENT`), created/updated timestamps.
- **FR-4.2** Statuses — exactly three: `TODO`, `IN_PROGRESS`, `COMPLETED`, displayed as three columns.
- **FR-4.3** Team Leader: create/edit/delete/assign tasks and change any task's status. Member: change the status of **tasks assigned to them** only (and only in projects they belong to). Advisor: read-only.
- **FR-4.4** Status changes call the backend API (`PATCH /api/v1/tasks/{id}/status`) and persist in MySQL — never browser-memory-only. Drag-and-drop on the board triggers the same endpoint.
- **FR-4.5** Assignee must be a MEMBER (or TEAM_LEADER) of the project — never an outsider, never an advisor.
- **FR-4.6** **Automatic overdue detection (mandatory):** a task is OVERDUE when `due_date < today` AND `status <> COMPLETED`. It is a *calculated flag*, not a stored column and not a fourth Kanban status. It disappears automatically when the task is completed or the due date is moved to the future.
- **FR-4.7** Overdue display: badge, due date, number of days overdue.
- **FR-4.8** Filters: search by title, status, priority, assignee, overdue-only. Sorting: by due date, by creation date.

### FR-5 Project Document Archiving
- **FR-5.1** Team Leaders and Members upload documents for their projects with a category (`REQUIREMENT_SPECIFICATION`, `DESIGN_DOCUMENT`, `TEST_REPORT`, `PROJECT_REPORT`, `PRESENTATION`, `OTHER`) and an optional description.
- **FR-5.2** Document record: id, project, uploaded by, original filename, stored filename (server-generated UUID — never trust user filenames), storage path, extension, size, category, description, upload timestamp.
- **FR-5.3** Upload limits: max size (10 MB default, configurable), extension whitelist (pdf, doc, docx, xls, xlsx, ppt, pptx, txt, md, zip, png, jpg, jpeg). Invalid uploads are rejected with clear messages. Path traversal is impossible by design (server-generated relative paths only).
- **FR-5.4** Files are stored on local disk **outside any publicly served directory** (`backend/uploads/{projectId}/{uuid}.{ext}`, path configurable).
- **FR-5.5** Download is an authorized backend endpoint that streams the file with the original filename (Content-Disposition). Unauthorized download → 403/404.
- **FR-5.6** Team Leader may delete documents (metadata + physical file).
- **FR-5.7** Listing supports category filtering; visible to all project participants.

### FR-6 Advisor Feedback
- **FR-6.1** Faculty Advisors can post feedback comments on documents **of projects they advise only**.
- **FR-6.2** Feedback fields: document, advisor, project, comment, timestamp — stored in MySQL.
- **FR-6.3** Feedback history is visible to all project participants (leaders and members included).
- **FR-6.4** Members and Team Leaders can never create advisor feedback (403).

### FR-7 Statistics & Visualization
- **FR-7.1** Per-project statistics: completion rate `completed / total × 100` (guarded against zero tasks), status distribution, member workload (total, completed, in-progress, to-do, overdue per member), overdue count, project overview numbers.
- **FR-7.2** Global dashboard aggregates across **only the projects the current user participates in** (leader → their projects, member → their projects, advisor → advised projects). No cross-user data leakage.
- **FR-7.3** Charts (ECharts): status doughnut chart, workload bar chart, completion progress. Real backend data only — no hardcoded values. Responsive (resize on window change), with titles/tooltips/legends and proper empty states.

## 5. Non-Functional Requirements

| Category | Requirement |
|---|---|
| Security | BCrypt hashing; JWT validation on every protected endpoint; project-membership authorization in backend; DTO-only responses; no stack traces/credentials in responses or logs; env-based secrets |
| Performance | Indexed FK/status/due-date columns; SQL-level date comparisons for overdue; lightweight aggregation at course-project scale; charts load from single statistics endpoints |
| Usability | Responsive desktop → mobile; loading/empty/error/success states on every major page; confirmations before destructive actions; breadcrumbs; consistent Element Plus design system |
| Maintainability | Clean 3-layer architecture; separation of concerns (controllers/services/repositories/entities/DTOs); meaningful names; no mega-classes |
| Reproducibility | README with exact setup steps, `schema.sql` + `sample_data.sql` executable on fresh MySQL 8, environment examples, documented demo accounts |
| Compatibility | Chrome, Edge, Firefox current versions; Windows 10/11 dev environment (documented) |

## 6. Constraints

1. **Mandatory stack** (course documents): Java 21, Spring Boot 3.x, Maven, Spring Web/Data JPA/Security, JWT, Bean Validation, Lombok, springdoc Swagger; Vue 3, Vite, Vue Router, Pinia, Element Plus, Apache ECharts, Axios; MySQL 8; local filesystem storage.
2. Spring Boot monolith — no microservices.
3. No real-time co-editing/preview, no chat/messaging.
4. No replacement of the stack with Node/Express/Firebase/Supabase/MongoDB; no mock APIs in the final app.
5. Role assignments exist only through project membership.
6. Development tools: VS Code/IntelliJ, MySQL Workbench, Swagger UI/Postman, Git/GitHub.

## 7. Permission Matrix

| Action | TEAM_LEADER | MEMBER | FACULTY_ADVISOR |
|---|:-:|:-:|:-:|
| Create project | ✅ (becomes leader) | ❌ | ❌ |
| Edit / delete own project | ✅ | ❌ | ❌ |
| View project, board, tasks, stats (participating projects) | ✅ | ✅ | ✅ advised only |
| Add / remove members, assign roles | ✅ | ❌ | ❌ |
| Create / edit / delete / assign tasks | ✅ | ❌ | ❌ |
| Change any task status | ✅ | ❌ | ❌ |
| Change status of own assigned task | ✅ | ✅ | ❌ |
| Upload documents | ✅ | ✅ | ❌ |
| Download documents | ✅ | ✅ | ✅ advised only |
| Delete documents | ✅ | ❌ | ❌ |
| Post advisor feedback | ❌ | ❌ | ✅ advised only |
| View feedback | ✅ | ✅ | ✅ |
| Edit own profile / change password | ✅ | ✅ | ✅ |

**Enforcement:** JWT filter authenticates; service-layer membership checks authorize; `@PreAuthorize` guards endpoints. Frontend route guards and hidden buttons are UX only — never the security boundary.

## 8. Traceability

- Course documents: `Course_Guidelines_and_Grading_Rubric.docx` (milestones, rubric) and `Project_Topic_Bank.docx` (Topic 4 requirements).
- Master prompt: `prompt.txt` (Part 1–24), followed throughout development.
- Feature checklist: [`FEATURE_CHECKLIST.md`](FEATURE_CHECKLIST.md) · Development plan: [`DEVELOPMENT_PLAN.md`](DEVELOPMENT_PLAN.md) · Design: [`../design/DESIGN.md`](../design/DESIGN.md)
