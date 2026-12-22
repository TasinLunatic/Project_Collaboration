# Test Report
## Project Kanban — Project Collaboration & Progress Kanban System

Date of last full run: 2026-12-22 · All results below were produced by actually executing the suites.

---

## 1. Summary

| Suite | Framework | Tests | Passed | Failed |
|---|---|---|---|---|
| Backend integration + unit | JUnit 5 · Spring Boot Test · MockMvc · H2 (MySQL mode) | 100 | 100 | 0 |
| Frontend unit | Vitest · Vue Test Utils · jsdom | 43 | 43 | 0 |
| **Total** | | **143** | **143** | **0** |

Plus: **12/12 live end-to-end smoke checks** executed against the real MySQL database
(2026-12-20, re-verified 2026-12-22) — see §4.

## 2. Backend suites

| Test class | Cases | Covers |
|---|---|---|
| `AuthIntegrationTest` | 28 | Registration (success, duplicate username/email 409, weak password, mismatch, invalid email, no password data in responses), login (username, email case-insensitive, wrong password 401, unknown user), protected endpoints 401, `/me`, logout, profile update (extended fields persist, blank normalization, taken email 409, invalid URL/phone 400), password change (wrong current, success invalidates old), user search, social-providers endpoint, OAuth user creation/linking/username collision |
| `ProjectIntegrationTest` | 22 | Creation rule (new user ✓ / pure member 403 / advisor 403), advisor assignment (unknown 404, self 400), invalid dates 400, member 403 + outsider 404 on update/delete, member add (username/email, duplicate 409, unknown 404, invalid role 400), member management 403, leadership transfer + last-leader protection, roster email privacy, project-list scoping, cascading delete |
| `TaskIntegrationTest` | 21 | Task CRUD + assignment (outsider 400, advisor 400, unassigned allowed), member moves own task (persisted in DB), member cannot move others' 403, member cannot edit/delete, advisor read-only but can view, leader full control, blank title 400, due-before-start 400, ghost project 404, outsider task read 404, all 7 filters + 2 sorts + invalid sort 400, **the four mandatory overdue cases** (past-due incomplete flagged, completed past-due not flagged, future-due not flagged, extended due date clears the flag) |
| `DocumentIntegrationTest` | 13 | Upload (metadata + bytes on disk verified, invalid type 400, oversize 400, empty 400, member ✓ / advisor 403, ghost project 404), category filter, download (exact bytes + filename header for leader/member/advisor, outsider 404), delete (leader only, physical file removed), project delete cleans files, feedback (advisor posts, member/leader 403, thread visible to participants, outsider 404, advisor of another project 404) |
| `StatisticsIntegrationTest` | 7 | Completion rate exact values (25.0/50.0/20.0), status distribution, workload incl. overdue, advisors excluded, empty project → zeros without errors, advisor can view / outsider 404, dashboard scoping across three users |
| `AvatarIntegrationTest` | 4 | Upload stores file + serves to self and project-mates (stranger 404, Cache-Control no-store), invalid type/oversize 400, replace removes old file, delete removes file + metadata |
| `JwtServiceTest` | 5 | Round-trip, tampered token, expired token, wrong-secret token, missing/short secret rejected at startup |

## 3. Frontend suites

| Test file | Cases | Covers |
|---|---|---|
| `constants.spec.js` | 6 | Kanban column order, status/priority/role metadata, chart colors, byte formatting |
| `dates.spec.js` | 5 | Date formatting without timezone shift, ISO datetimes, em-dash for null/garbage, `todayISO` shape |
| `auth-store.spec.js` | 5 | Session lifecycle: login/register persist token+user to localStorage, `clearSession`, `fetchProfile`, unauthenticated start |
| `theme.spec.js` | 3 | Dark/light toggle persists, saved preference respected, OS-preference fallback |
| `sidebar-nav.spec.js` | 9 | Workspace items, active route, project shortcuts with status dots, navigation + emit, collapsed rail hides labels, profile chip navigates to Settings, logout button visibility |
| `project-list.spec.js` | 7 | Heading + tabs, default grid, search filter, status tab filter, no-match empty state, list-view switch + persistence, Add Project hidden for non-creators |
| `user-avatar.spec.js` | 4 | Initials fallback, endpoint URL, cache-busting versions, global reload on avatar bump |
| `auth-pages.spec.js` | 4 | Split-screen branding, 3 social buttons, disabled-provider setup dialog, callback stores session and lands on dashboard |

## 4. Live end-to-end verification (real MySQL 8.0.46)

Executed through the frontend proxy (`localhost:3001` → `localhost:8080` → MySQL) — the exact path the browser uses:

| # | Check | Expected | Actual |
|---|---|---|---|
| 1 | Request without token | 401 | ✅ |
| 2 | Login as teamleader | 200 + JWT | ✅ |
| 3 | Same user, per-project roles (leader P1 / member P2) | both visible | ✅ |
| 4 | Overdue task flagged with day count | flagged, N days | ✅ |
| 5 | Dashboard aggregates | 7 projects, 31 tasks, 48.4% | ✅ |
| 6 | Member moves another member's task | 403 | ✅ |
| 7 | Member moves own task | 200, persisted | ✅ |
| 8 | Brand-new user reads foreign project | 404 (no leak) | ✅ |
| 9 | Advisor uploads document | 403 | ✅ |
| 10 | Upload → member download (bytes match) → advisor feedback → visible to member → delete | full flow | ✅ |
| 11 | CORS preflight for `http://localhost:3001` | allow headers | ✅ |
| 12 | Privacy: email hidden in roster, own email still visible · avatar visible to project-mates only | enforced | ✅ |

## 5. Bugs found and fixed during development (all real)

| # | Bug | Root cause | Fix |
|---|---|---|---|
| 1 | Project deletion returned 409 | H2's generated DDL lacked `ON DELETE CASCADE` | `@OnDelete(CASCADE)` on child `@ManyToOne` FKs (matches `schema.sql`) |
| 2 | Sample data rejected by MySQL | A demo task had `due_date < start_date` — caught by our own CHECK constraint | Fixed dates; this validated the DB-level checks |
| 3 | `addMember` returned 500 | `MemberMapper.toDto` signature changed, two call sites still passed one argument | Updated all call sites |
| 4 | JsonPath assertion failed for hidden email | Filtered JSON paths return a list (`[null]`), not `null` | `value(contains(nullValue()))` |
| 5 | Tests read `storagePath` from API responses | Field is deliberately internal | Tests read the entity via the repository |
| 6 | Sidebar profile chip click did nothing (user-reported) | `el-tooltip` wrapped inside `el-dropdown` swallowed the click | Plain button → direct navigation to Settings + separate logout button |
| 7 | Uploaded avatar not visible app-wide (user-reported) | Avatars that 404'd once stayed stuck on initials | Global avatar version — every avatar reloads after any upload/remove |
| 8 | Backend crashed with OAuth starter present | `InMemoryClientRegistrationRepository` rejects empty lists | No-op repository lambda when no providers are configured |
| 9 | Migration 005 aborted mid-way | `SELECT 4, 4, ...` derived table had duplicate column names | Rewrote name-based, duplicate-safe migration |

## 6. Remaining limitations (honest)

- Social sign-in requires provider credentials (GitHub/Google) — the UI shows a guided setup dialog otherwise; Apple is documented but not bundled.
- No email notifications or in-app real-time updates (out of scope per course documents).
- JWT lives in `localStorage` (documented trade-off); sessions are created only transiently for the OAuth redirect dance.
- Full Element Plus + ECharts imports make vendor bundles ~500 kB–1 MB gzipped splits (acceptable for the course; documented in `vite.config.js`).
