# API Documentation
## Project Kanban — REST API Reference

- Base URL: `http://localhost:8080/api/v1`
- Interactive docs: **Swagger UI** at `http://localhost:8080/swagger-ui.html`
- Authentication: `Authorization: Bearer <JWT>` on every protected endpoint
- All responses are JSON; every error uses one envelope:

```json
{
  "timestamp": "2026-12-22T10:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Only the Team Leader can perform this action",
  "path": "/api/v1/projects/1",
  "fieldErrors": { "title": "Task title is required" }
}
```

**Status-code contract:** 401 unauthenticated · 403 authenticated but the project role doesn't allow it · 404 resource missing **or hidden from you** (non-members can't tell whether a foreign project exists) · 400 invalid input · 409 duplicates/conflicts.

---

## Authentication (`/auth`)

| Method | Endpoint | Notes |
|---|---|---|
| POST | `/auth/register` | fullName, username, email, password, confirmPassword → 201 + JWT. Password policy: 8–64 chars, upper + lower + digit. Duplicates → 409 |
| POST | `/auth/login` | username (accepts email too), password → 200 + JWT. Wrong credentials → 401 generic message |
| POST | `/auth/logout` | stateless: the client discards the token |
| GET | `/auth/me` | current user's full profile |
| GET | `/auth/social-providers` | **public** — which social providers are enabled (drives the login-page buttons) |

## Users & profile (`/users`)

| Method | Endpoint | Notes |
|---|---|---|
| GET | `/users/me` | full profile incl. privacy + avatar path |
| PUT | `/users/me` | fullName, email (required) + phone, jobTitle, department, location, bio, githubUrl, linkedinUrl, showEmail (optional; blank → null; absent → unchanged) |
| PUT | `/users/me/password` | currentPassword, newPassword, confirmPassword |
| GET | `/users/search?q=` | ≥2 chars, max 10 results (id, username, fullName) |
| POST | `/users/me/avatar` | multipart `file` — PNG/JPG/JPEG, max 2 MB; replaces existing |
| DELETE | `/users/me/avatar` | removes the picture |
| GET | `/users/{userId}/avatar` | profile picture — **only the user or project-mates** (404 otherwise), `Cache-Control: no-store` |

## Projects (`/projects`)

| Method | Endpoint | Notes |
|---|---|---|
| POST | `/projects` | Team Leader (or new user) creates; creator becomes TEAM_LEADER. Optional `advisorUsernameOrEmail`. 403 for pure members/advisors |
| GET | `/projects` | all projects you participate in, with `myRole`, leader/advisor names, live task stats |
| GET | `/projects/{id}` | full detail (members, leader, advisors, stats). 404 for outsiders |
| PUT | `/projects/{id}` | Team Leader only; deadline ≥ start date enforced |
| DELETE | `/projects/{id}` | Team Leader only; cascades members/tasks/documents/feedback + physical files |

## Project members (`/projects/{id}/members`)

| Method | Endpoint | Notes |
|---|---|---|
| GET | `/projects/{id}/members` | participants only; email included per the member's privacy setting |
| POST | `/projects/{id}/members` | `{ usernameOrEmail, role }` — role must be MEMBER or FACULTY_ADVISOR; duplicate 409 |
| PUT | `/projects/{id}/members/{membershipId}` | `{ role }` — promoting a member is the leadership transfer; last leader protected (409) |
| DELETE | `/projects/{id}/members/{membershipId}` | last Team Leader cannot be removed (409) |

## Tasks (`/projects/{id}/tasks` + `/tasks/{id}`)

| Method | Endpoint | Notes |
|---|---|---|
| POST | `/projects/{projectId}/tasks` | Team Leader only; new tasks start TODO. Assignee must be a MEMBER/TEAM_LEADER of the project |
| GET | `/projects/{projectId}/tasks` | filters: `status`, `priority`, `assigneeId`, `search`, `overdueOnly` · sorting: `sort=due_date\|created_at`, `dir=asc\|desc` |
| GET | `/tasks/{taskId}` | participants only; response includes computed `overdue` + `daysOverdue` |
| PUT | `/tasks/{taskId}` | Team Leader only (title, description, assignee, dates, priority) |
| PATCH | `/tasks/{taskId}/status` | **the Kanban move** — Team Leader: any task; Member: only own assigned tasks (403 otherwise); advisor: 403 |
| DELETE | `/tasks/{taskId}` | Team Leader only |

## Documents (`/projects/{id}/documents` + `/documents/{id}`)

| Method | Endpoint | Notes |
|---|---|---|
| POST | `/projects/{projectId}/documents` | multipart `file` + optional `category` (`REQUIREMENT_SPECIFICATION`, `DESIGN_DOCUMENT`, `TEST_REPORT`, `PROJECT_REPORT`, `PRESENTATION`, `OTHER`) + `description`. Team Leader or Member only. Whitelist + 10 MB cap enforced server-side |
| GET | `/projects/{projectId}/documents` | optional `category` filter; newest first |
| GET | `/documents/{documentId}` | metadata |
| GET | `/documents/{documentId}/download` | authorized stream; original filename in `Content-Disposition` (RFC 5987) |
| DELETE | `/documents/{documentId}` | Team Leader only; removes row + physical file |

## Advisor feedback (`/documents/{id}/feedback`)

| Method | Endpoint | Notes |
|---|---|---|
| POST | `/documents/{documentId}/feedback` | `{ comment }` — **only the FACULTY_ADVISOR of the document's project** (others 403; non-members 404) |
| GET | `/documents/{documentId}/feedback` | thread, oldest first; all participants |

## Statistics

| Method | Endpoint | Notes |
|---|---|---|
| GET | `/projects/{projectId}/statistics` | tasks summary + status distribution + member workload (advisors excluded) |
| GET | `/projects/{projectId}/statistics/task-status` | `{ TODO, IN_PROGRESS, COMPLETED }` always present (0s included) |
| GET | `/projects/{projectId}/statistics/member-workload` | per-member total/completed/inProgress/todo/overdue |
| GET | `/dashboard/statistics` | aggregates across **only** the caller's projects + per-project entries |

All statistics are computed live (completion rate = completed/total × 100, zero-task safe) and scoped to the caller — participants only, 404 for outsiders.

## Social sign-in (OAuth2)

- `GET /oauth2/authorization/{github|google}` — present only when the provider is configured in the backend env; completes with a redirect to `FRONTEND_URL/auth-callback?token=…&user=…`
- Accounts link by email when the provider email matches an existing account; otherwise a new account is created automatically.

## Example — the Kanban move

```bash
curl -X PATCH http://localhost:8080/api/v1/tasks/5/status \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"status":"COMPLETED"}'
```

Member tries it on someone else's task → **403**. Team Leader on any task → **200** with the updated card (including the recomputed `overdue` flag).
