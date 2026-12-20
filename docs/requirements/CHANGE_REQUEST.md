# Change Request 1 — UI Theme, Extended Profile & Port Change

Date: 2026-12-20 · Requested by: the project owner (student)

## 1. Requirements change analysis

Three changes were requested after the working MVP:

| # | Request | Type |
|---|---|---|
| CR-1 | Futuristic visual design | Frontend (design system) |
| CR-2 | Dark mode + light mode with a toggle | Frontend + chart theming |
| CR-3 | Richer profile: users can fill in all their details | Database + backend + frontend |
| CR-4 | Frontend dev server on `http://localhost:3001` | Config |

## 2. Affected database tables

| Table | Change |
|---|---|
| `users` | +7 nullable columns: `phone`, `job_title`, `department`, `location`, `bio`, `github_url`, `linkedin_url` |

- Canonical schema updated in `database/schema.sql` (fresh installs).
- Migration for existing databases: `database/migrations/002_add_profile_fields.sql` (applied to the live DB on 2026-12-20).

## 3. Affected APIs

| Endpoint | Change |
|---|---|
| `GET /api/v1/users/me`, `GET /api/v1/auth/me` | Response now includes the 7 extended fields (nullable) |
| `PUT /api/v1/users/me` | Accepts the 7 new fields; blank values normalize to `null`; URLs must be valid http(s) links, phone validated with a permissive pattern |

**Backward compatibility:** all new request fields are optional and all new response fields nullable — old clients keep working unchanged.

## 4. Affected frontend components

- `styles/main.css` — rewritten as a token-based design system with light + `html.dark` themes (glass surfaces, gradient accents, glows, slim scrollbars).
- `composables/useTheme.js` (new) — module-level dark state; persists to `localStorage`, falls back to OS preference; applied before mount (no flash).
- `main.js` — imports Element Plus dark CSS vars; initializes the theme.
- `MainLayout.vue` — sun/moon toggle button in the header.
- `TaskStatusDoughnut.vue`, `MemberWorkloadBar.vue` — chart chrome (ink, grid, tooltips, segment gaps) now adapts to the theme; status fill colors stay constant (they carry state + labels).
- `ProfileView.vue` — rebuilt: identity card (avatar, bio, job/department/location, member-since, GitHub/LinkedIn/email links) + personal details form + security card.
- `LoginView.vue`, `RegisterView.vue` — gradient mesh backgrounds + glass cards.
- `vite.config.js` — dev port 3001.
- Backend `.env.properties` / `application.yml` / `.env.example.properties` — CORS allows `http://localhost:3001`.

## 5. Verification (2026-12-20)

- Backend tests: **90/90 green**, including 2 new tests (extended fields persist + normalize blanks; invalid URL/phone rejected with field errors).
- Frontend tests: **19/19 green**, including 3 new theme-composable tests (toggle persists, saved preference, fallback).
- Frontend production build: passes.
- Live MySQL: migration applied, columns verified with `SHOW COLUMNS`; extended profile saved through the live API; login + CORS verified from origin `http://localhost:3001`.
- Regression: all previous smoke-test flows unaffected (no existing features broken).

## 6. Known trade-offs (documented for the defense)

- Dark mode is a *selected* theme (own token set + Element Plus dark vars), not an automatic filter of the light one.
- Chart status colors are constant across themes by design (they carry meaning and always ship with labels/legend/tooltips); only chart chrome adapts.
- The frontend port change required re-verifying CORS — the backend accepts both `3001` and `5173` origins in the local env.
