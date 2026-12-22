# Feature Checklist & Progress Tracker

**Legend:** `[ ]` not started · `[~]` in progress · `[x]` implemented · `[✓]` implemented **and** tested (build + automated tests executed)

Last updated: 2026-12-20

---

## Day 1–2 — Requirements & Design
- [✓] Course documents read (guidelines + topic bank)
- [✓] Topic 4 requirements confirmed and scoped
- [✓] `docs/requirements/REQUIREMENTS.md`
- [✓] Feature checklist (this file)
- [✓] `docs/requirements/DEVELOPMENT_PLAN.md`
- [✓] `docs/design/DESIGN.md` (architecture, ER, workflows, permission matrix, API overview, wireframes)
- [✓] Diagrams: ER, task-status flow, membership workflow, permission pipeline (`docs/diagrams/`)
- [✓] `database/schema.sql`
- [✓] `database/sample_data.sql`
- [✓] `database/README.md`

## Day 3 — Backend foundation & Authentication
- [✓] Maven project, pom.xml (Java 21, Spring Boot 3.5.4, deps)
- [✓] Config: application.yml + .env.properties mechanism, CORS, OpenAPI
- [✓] JPA entities (6 tables) + repositories
- [✓] JWT service + security filter chain + JSON 401/403 handlers
- [✓] Register / login / logout / me endpoints + DTOs + validation
- [✓] Profile view/edit + password change endpoints + user search
- [✓] Global exception handler (`@RestControllerAdvice`)
- [✓] Auth & security tests (JUnit 5, H2 MySQL mode) — 26/26 green (2026-12-20)
- [✓] Backend compiles + tests green (`mvn test`)

## Day 4 — Projects & Team management (backend)
- [✓] Project CRUD endpoints + leader rules + creation rule (D11: leaders + new users)
- [✓] Member add/remove/role-change endpoints + duplicate/last-leader rules
- [✓] User search for member addition
- [✓] Project & membership tests — 47/47 green (2026-12-20)

## Day 5 — Tasks & Kanban API (MVP backend)
- [✓] Task CRUD + assignment rules (assignee must be project member)
- [✓] `PATCH /tasks/{id}/status` with role rules (member: own tasks only)
- [✓] Overdue calculation (service + SQL) and 4-case overdue tests
- [✓] Task filters/sorting endpoints
- [✓] Task & overdue tests — 75/75 green (2026-12-20)

## Day 7 (pulled forward) — Statistics backend
- [✓] Statistics endpoints: project stats, task-status distribution, member workload, dashboard
- [✓] Analytics tests — completion rate, distribution, workload, empty-project, scoping — green

## Day 5–6 — Frontend foundation, Projects, Kanban UI
- [✓] Vite + Vue 3 scaffold, Element Plus, Pinia, Axios, ECharts, design system
- [✓] Auth pages (login/register) + auth store + token interceptor (401 → login)
- [✓] Main layout (sidebar, topbar, breadcrumbs, responsive nav + drawer, profile dropdown)
- [✓] Router + guards + permission-aware UI (New Project button mirrors backend rule D11)
- [✓] Dashboard (stat cards + doughnut + per-project progress, empty/error states)
- [✓] Project list / create-edit / details (tabs: Overview, Kanban, Team)
- [✓] Team management UI (search + add member, role change, remove, last-leader note)
- [✓] Kanban board: 3 columns, drag-and-drop (vuedraggable), overdue badges, filters, sort, task dialogs
- [✓] Analytics page (project selector, stat cards, doughnut, workload bars + table view)
- [✓] Frontend unit tests (Vitest) — 16/16 green (2026-12-20)
- [✓] Frontend production build passes (`vite build`, vendor chunks split)

## Day 7 — Documents, Feedback, Analytics
- [✓] Document upload (multipart, validation) + list + detail + download + delete (backend + UI)
- [✓] Advisor feedback UI (post on advised projects, view thread)
- [✓] Statistics endpoints (project + dashboard)
- [✓] Analytics page: ECharts doughnut/bar/completion, real data
- [✓] Analytics tests — pass (completion rate, distribution, workload, empty, scoping)
- [✓] Document/feedback tests — 88/88 backend green (2026-12-20)
- [✓] Physical file cleanup verified (document delete + project delete)

## Day 8 — MySQL verification & peer testing prep
- [✓] Run `schema.sql` + `sample_data.sql` on real MySQL 8 (2026-12-20, server 8.0.46)
- [✓] End-to-end verification of all three roles against MySQL — 12/12 smoke checks passed
      (401/403/404 matrix, per-project roles, overdue flag on real data, member restrictions,
      advisor restrictions, full document upload/download/feedback/delete flow, CORS)
- [✓] Peer-testing bug report template (`docs/testing/BUG_REPORT_TEMPLATE.md`)

## Change Request 1 (2026-12-20) — theme, profile, port
- [✓] Futuristic design system (glass surfaces, gradient accents, glows, slim scrollbars)
- [✓] Dark mode + light mode toggle (persisted, OS-preference fallback, Element Plus dark vars)
- [✓] Theme-aware charts (chrome adapts; status fills constant by design)
- [✓] Extended profile: +7 DB columns, migration for live DB, API + validation + tests
- [✓] Profile page rebuilt (identity card, details form, security card, contact links)
- [✓] Frontend port moved to http://localhost:3001 (+ CORS verified)
- [✓] Impact analysis documented in docs/requirements/CHANGE_REQUEST.md

## Change Request 3 (2026-12-22) — Settings page & privacy
- [✓] Fixed sidebar profile chip click (plain button → navigates directly, no dropdown/tooltip wrappers)
- [✓] Settings page with tabs: Personal / Privacy / Security / Help
- [✓] Personal: identity card + full details form (moved from Profile page)
- [✓] Privacy: email-visibility toggle — REAL backend enforcement (users.show_email, roster filtering, own email always visible) + data & privacy notes
- [✓] Security: password change + session info + logout
- [✓] Help: per-project advisor contacts, how-to FAQ, troubleshooting guide
- [✓] Dedicated logout button in the sidebar profile section
- [✓] Backend tests 91/91 · Frontend tests 28/28 · live MySQL migration + E2E verified

## Change Request 4 (2026-12-22) — Profile pictures
- [✓] Avatar upload in Settings → Personal (PNG/JPG/JPEG, max 2 MB, replace/remove)
- [✓] Backend: users.avatar_path + migration 004, authorized serving (self or project-mates only, 404 otherwise, Cache-Control no-store)
- [✓] UserAvatar component with initials fallback wired app-wide (sidebar, team, kanban, project members, feedback, settings)
- [✓] Backend tests 95/95 · Frontend tests 38/38 · live MySQL E2E verified

## Change Request 5 (2026-12-22) — Premium auth pages & social sign-in
- [✓] Split-screen login/register (deep-navy brand panel with grid/glow decorations, feature list, form panel)
- [✓] Social buttons: Google / GitHub / Apple with brand marks
- [✓] Real OAuth2 backend: providers built from env credentials (GITHUB/GOOGLE_CLIENT_ID+SECRET),
      OAuth2 success handler issues our JWT, accounts link by email, synthesized identity for new users
- [✓] Honest disabled-state dialog with exact enable steps (no fake buttons)
- [✓] /auth/social-providers public endpoint + /auth-callback route (session from URL, cleaned on land)
- [✓] Unknown paths return 404 JSON (was 500)
- [✓] Backend tests 100/100 · Frontend tests 43/43 · live E2E verified

## Day 9 — Bug fixing & final verification
- [✓] All fixes verified with regression tests (see docs/testing/TEST_REPORT.md §5)
- [✓] Full regression: backend 100/100 · frontend 43/43 · builds green (2026-12-22)
- [✓] `README.md` (setup verified step by step, incl. migrations & troubleshooting)
- [✓] `docs/testing/TEST_REPORT.md` with real results
- [✓] `docs/API_DOCUMENTATION.md` + Swagger UI confirmed

## Day 10 — Defense preparation
- [✓] `docs/AI_USAGE_LOG.md` (with sections for the student to complete)
- [✓] `docs/FINAL_DEFENSE_PREPARATION.md` (code-anchored Q&A + demo scripts)
- [✓] Live demo script (3–5 min) + code walkthrough script (2–3 min)
- [~] Presentation slides — outline lives in the defense doc; build the deck from it
- [~] Final acceptance checklist (Part 23 of prompt) — all automated gates green; student to do the final click-through

## Final acceptance checklist (Part 23)
- [ ] Authentication: register, login, JWT, profile, BCrypt
- [ ] Projects: leader CRUD, member mgmt, project-level roles, data isolation
- [ ] Kanban: 3 columns, create/assign/edit/delete, status persists in MySQL, overdue works
- [ ] Documents: upload/download/organize, authorization, advisor feedback
- [ ] Analytics: completion rate, distribution, workload — real backend data
- [ ] Security: all three roles restricted correctly, unauthorized API/file access blocked
- [ ] Engineering: backend builds, frontend builds, SQL executes, tests execute, no console errors
- [ ] Course submission: design materials, MVP, change-request response, peer issues, AI log, ER + workflow diagrams, test report, presentation, defense prep
