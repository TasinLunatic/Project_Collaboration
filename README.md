# Project Kanban — Project Collaboration & Progress Kanban System

A modern web platform for software project teams: coordinate work on Kanban boards, assign responsibilities, archive project documents with faculty advisor review, and track progress with live analytics.

Built for **Topic 4** of the 10-Day Intensive Software Project Training course.

![Stack](https://img.shields.io/badge/Java-21-blue) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-green) ![Vue](https://img.shields.io/badge/Vue-3-brightgreen) ![MySQL](https://img.shields.io/badge/MySQL-8-orange)

---

## ✨ Features

- **Accounts** — registration, login (email or username), JWT sessions, rich profiles with profile pictures and privacy controls
- **Social sign-in** — Google / GitHub buttons that activate automatically when OAuth credentials are configured (Apple documented, not bundled)
- **Projects** — create (you become Team Leader), search, status tabs (Started / On Hold / Completed), grid & list views
- **Team management** — add members by username/email, project-level roles (Team Leader / Member / Faculty Advisor), leadership transfer, last-leader protection
- **Kanban** — three columns (To Do → In Progress → Completed), drag-and-drop, **automatic overdue detection** (computed, never stored), 7 filters + 2 sorts
- **Documents** — upload/download with extension + size validation, categories, server-generated storage names (no path traversal), advisor feedback threads
- **Analytics** — completion rate, status distribution doughnut, per-member workload bars (ECharts), live dashboard aggregates scoped to your projects
- **Design** — premium SaaS UI (Linear/Notion-inspired), light + dark mode, collapsible sidebar with project shortcuts, favicon set

## 🧱 Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | Vue 3 (Composition API) · Vite · Vue Router · Pinia · Element Plus · Apache ECharts · Axios · vuedraggable · lucide-vue-next |
| Backend | Java 21 · Spring Boot 3.5 · Spring Web / Data JPA / Security · JWT (jjwt) · OAuth2 Client · Bean Validation · Lombok · springdoc (Swagger UI) |
| Database | MySQL 8 (utf8mb4, foreign keys, indexes, CHECK constraints) |
| Storage | Local filesystem (`backend/uploads/`, outside any public directory) |
| Testing | JUnit 5 + Spring Boot Test + Mockito (H2 in MySQL mode) · Vitest + Vue Test Utils |

## 🗂️ Project Structure

```
project-collaboration-kanban/
├── backend/            Spring Boot REST API (com.projectkanban)
│   ├── src/main/java/…/config · controller · service · repository
│   │                    · entity · dto · mapper · security · exception · util
│   ├── src/test/       100 integration/unit tests (H2, MySQL mode)
│   ├── uploads/        local file storage (gitignored)
│   └── .env.properties local secrets (gitignored; .env.example.properties is the template)
├── frontend/           Vue 3 SPA (port 3001)
│   ├── src/components · views · layouts · services · stores · composables · utils
│   ├── public/         favicon set
│   └── tests/          43 unit tests (Vitest)
├── database/
│   ├── schema.sql      canonical schema (fresh installs)
│   ├── sample_data.sql demo accounts, 6 projects, 31 tasks
│   └── migrations/     incremental migrations for existing databases
└── docs/               requirements, design, diagrams, testing, defense prep
```

## 📋 Prerequisites

| Tool | Version |
|---|---|
| JDK | 21 |
| Maven | 3.9+ |
| Node.js | 18+ (developed on 22) |
| MySQL Server | 8.x (developed on 8.0.46) |
| MySQL Workbench | optional but handy |

## 🗄️ Database Setup (one-time)

1. Make sure the MySQL service is running (Windows: `net start MySQL80`).
2. Run the schema and sample data (Workbench or CLI):

```bash
"C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe" -u root -p < database/schema.sql
"C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe" -u root -p < database/sample_data.sql
```

3. If you upgraded from an older version of this project, apply the migrations in
   `database/migrations/` in order instead of the sample data.

## ⚙️ Backend Configuration

Create the local env file (never committed):

```bash
cd backend
copy .env.example.properties .env.properties
```

Fill in at least:

| Variable | Description |
|---|---|
| `DB_PASSWORD` | your MySQL password |
| `JWT_SECRET` | any random string ≥ 32 chars (the app refuses to start without it) |
| `JWT_EXPIRATION_MS` | token lifetime (default 86400000 = 24 h) |
| `CORS_ALLOWED_ORIGINS` | frontend origins (default `http://localhost:3001`) |
| `FILE_STORAGE_PATH` | upload folder (default `./uploads`) |
| `GITHUB_CLIENT_ID` / `GITHUB_CLIENT_SECRET` | optional — enables GitHub sign-in |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | optional — enables Google sign-in |
| `FRONTEND_URL` | for the OAuth redirect (default `http://localhost:3001`) |

> The env file is loaded from `backend/.env.properties` **or** `./backend/.env.properties`,
> so the app starts correctly from either folder.

## ▶️ Run It

**Terminal 1 — backend** (http://localhost:8080):

```bash
mvn -f backend/pom.xml spring-boot:run
```

Swagger UI: <http://localhost:8080/swagger-ui.html>

**Terminal 2 — frontend** (http://localhost:3001):

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:3001** and log in.

### Production build

```bash
npm --prefix frontend run build        # output in frontend/dist
mvn -f backend/pom.xml -DskipTests package   # executable jar in backend/target
```

## 👤 Sample Accounts (development only)

| Username | Password | Role example |
|---|---|---|
| `teamleader` | `Team@123` | Team Leader of most projects, Member of the Campus Event app |
| `sarah` | `Member@123` | Member of P1/P3/P4/P6, Team Leader of P2 |
| `omar` | `Member@123` | Member of several projects |
| `advisor` | `Advisor@123` | Faculty Advisor of P1–P5 |

The sample data contains **6 projects** across all statuses (Started / Completed / On Hold),
31 tasks with realistic dates (generated with `CURDATE()` offsets, so the **overdue demo
works on any day**), and all four priorities.

## 🧪 Tests

```bash
mvn -f backend/pom.xml test     # 100 tests — H2 in MySQL mode, no DB server needed
npm --prefix frontend test      # 43 Vitest tests
```

See [`docs/testing/TEST_REPORT.md`](docs/testing/TEST_REPORT.md) for the full test report.

## 🔐 Security Notes

- Passwords are BCrypt-hashed; hashes never leave the backend.
- JWT is signed with an environment secret; the app refuses to start without one.
- Authorization is **project-membership based** and enforced in the service layer —
  hidden UI is never the security boundary. Non-members get **404** (no project leaks),
  insufficient roles get **403**, unauthenticated requests get **401**.
- Uploads are stored under server-generated UUID names outside any public folder and
  served only through authorized endpoints. Extension whitelist + size caps enforced
  server-side.
- Profile pictures are visible only to people who share a project with you.
- The JWT is kept in `localStorage` (trade-off documented in `docs/design/DESIGN.md` §7).

## 🔧 Troubleshooting

| Symptom | Fix |
|---|---|
| Frontend shows "Cannot reach the server" | The backend isn't running — start it and wait for `Started ProjectKanbanApplication` |
| Backend fails with JWT_SECRET message | Create `backend/.env.properties` with a ≥32-char `JWT_SECRET` |
| Backend fails with a database error | MySQL service down, or wrong `DB_PASSWORD` in `.env.properties` |
| `Port 8080 was already in use` | `netstat -ano | findstr :8080` → `taskkill /PID <pid> /F` |
| Upload rejected | Allowed: pdf, doc, docx, xls, xlsx, ppt, pptx, txt, md, zip, png, jpg, jpeg · max 10 MB (avatars: png/jpg/jpeg, 2 MB) |
| Can't drag a task card | Members can only move tasks assigned to themselves |
| Charts are empty | The project has no tasks yet |
| Favicon looks old | Hard-refresh (Ctrl+Shift+R) — browsers cache favicons |
| Social buttons show a setup dialog | Expected without provider credentials; the dialog lists the exact steps to enable GitHub/Google |

## 📚 Documentation

- Requirements & roles — [`docs/requirements/REQUIREMENTS.md`](docs/requirements/REQUIREMENTS.md)
- Architecture, ER diagram, workflows — [`docs/design/DESIGN.md`](docs/design/DESIGN.md)
- Change requests 1–5 — [`docs/requirements/CHANGE_REQUEST.md`](docs/requirements/CHANGE_REQUEST.md)
- API reference — [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md) (interactive: Swagger UI)
- Test report — [`docs/testing/TEST_REPORT.md`](docs/testing/TEST_REPORT.md)
- Defense prep (code-anchored Q&A + demo scripts) — [`docs/FINAL_DEFENSE_PREPARATION.md`](docs/FINAL_DEFENSE_PREPARATION.md)
- AI usage log — [`docs/AI_USAGE_LOG.md`](docs/AI_USAGE_LOG.md)

## 📄 License

MIT — see [LICENSE](LICENSE).
