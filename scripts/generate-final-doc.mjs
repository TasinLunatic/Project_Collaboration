/**
 * Generates final_project.doc — the consolidated project documentation as a
 * Word-compatible RTF document (opens directly in Microsoft Word).
 *
 * Includes: overview, stack, architecture, database, roles, business rules,
 * API reference, security, test report, setup guide, change requests, AI
 * usage log, defense preparation — plus YELLOW HIGHLIGHTED screenshot
 * placeholders (S1..S18) exactly where each capture belongs, and a full
 * screenshot appendix with step-by-step capture instructions.
 *
 * Usage:  node scripts/generate-final-doc.mjs
 * Output: final_project.doc (repository root)
 */

import { writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const OUT = join(dirname(fileURLToPath(import.meta.url)), '..', 'final_project.doc')

// ---------------------------------------------------------------------------
// RTF building blocks
// ---------------------------------------------------------------------------
const COLOR = {
  navy: 1,
  indigo: 2,
  gray: 3,
  red: 4,
  green: 5,
  amber: 6
}
const HEADER = String.raw`{\rtf1\ansi\ansicpg1252\deff0
{\fonttbl{\f0\froman\fcharset0 Calibri;}{\f1\fmodern\fcharset0 Consolas;}}
{\colortbl ;\red31\green41\blue55;\red79\green70\blue229;\red100\green116\blue139;\red180\green35\blue24;\red6\green118\blue71;\red180\green83\blue9;}
`

const esc = (s) =>
  String(s)
    .replace(/\\/g, '\\\\')
    .replace(/\{/g, '\\{')
    .replace(/\}/g, '\\}')
    .replace(/[\u2018\u2019]/g, "'")
    .replace(/[\u201C\u201D]/g, '"')
    .replace(/[\u2013\u2014]/g, '-')
    .replace(/\u2026/g, '...')
    .replace(/\u2192/g, '->')
    .replace(/\u00B7/g, '-')
    .replace(/\u00D7/g, 'x')
    .replace(/\u2265/g, '>=')
    .replace(/\u2713|\u2705/g, '[OK]')
    .replace(/[^\x20-\x7E\n]/g, '?')

/** Inline markup: **bold** and `code` */
const fmt = (s) =>
  esc(s)
    .replace(/\*\*(.+?)\*\*/g, '{\\b $1\\b0}')
    .replace(/`([^`]+)`/g, '{\\f1 $1\\f0}')

const p = (s) => `{\\pard\\sa140\\fs22 ${fmt(s)}\\par}\n`
const pSmall = (s) => `{\\pard\\sa120\\fs19\\cf3 ${fmt(s)}\\par}\n`
const bullet = (s) => `{\\pard\\li400\\fi-300\\sa70\\fs22 \\bullet\\tab ${fmt(s)}\\par}\n`
const num = (i, s) => `{\\pard\\li400\\fi-300\\sa70\\fs22 ${i}.\\tab ${fmt(s)}\\par}\n`
const h1 = (s) => `{\\pard\\sa260\\sb420\\b\\fs32\\cf2 ${esc(s)}\\b0\\par}\n`
const h2 = (s) => `{\\pard\\sa160\\sb280\\b\\fs24\\cf1 ${esc(s)}\\b0\\par}\n`
const code = (s) =>
  `{\\pard\\li400\\sa140\\f1\\fs18\\cf3 ${esc(s).split('\n').join('\\line ').trimEnd()}\\f0\\par}\n`
const hr = () => `{\\pard\\sa240\\sb240\\brdrb\\brdrs\\brdrw10\\brdrcf3 \\par}\n`

const CW = 8640 // usable width in twips
function table(headers, rows, widths) {
  const n = headers.length
  const w = widths || headers.map(() => Math.floor(CW / n))
  const cells = w.map((x, i) => w.slice(0, i + 1).reduce((a, b) => a + b, 0))
  let out = '\\trowd\\trgaph80\n'
  w.forEach((x) => (out += `\\clbrdrb\\brdrs\\brdrw10\\brdrcf3\\cellx${x}\n`))
  out += headers.map((h) => `{\\pard\\intbl\\b\\cf1 ${fmt(h)}\\cell\\b0}`).join('') + '\\row\n'
  for (const row of rows) {
    out += '\\trowd\\trgaph80\n'
    w.forEach((x) => (out += `\\clbrdrb\\brdrs\\brdrw10\\brdrcf3\\cellx${x}\n`))
    out += row.map((c) => `{\\pard\\intbl ${fmt(c)}\\cell}`).join('') + '\\row\n'
  }
  return out
}

/** Yellow-highlighted screenshot placeholder. */
function screenshot(n, title, how) {
  return (
    '\\trowd\\trgaph80\\clcbpat6\\clbrdrt\\brdrs\\brdrw10\\brdrcf6\\clbrdrb\\brdrs\\brdrw10\\brdrcf6\\cellx' +
    CW +
    '\n' +
    `{\\pard\\intbl\\sb60\\b\\cf1 >>> SCREENSHOT ${n} HERE: ${fmt(title)} >>>\\b0\\par}` +
    `{\\pard\\intbl\\sa80\\sb60\\fs20 ${fmt(how)}\\par}` +
    '\\cell\\row\n'
  )
}

// ---------------------------------------------------------------------------
// Content
// ---------------------------------------------------------------------------
let doc = HEADER

// Title page
doc += '{\\pard\\qc\\sb600\\sa200\\b\\fs48\\cf2 Project Kanban\\b0\\par}\n'
doc += '{\\pard\\qc\\sa160\\fs30 Project Collaboration & Progress Kanban System\\par}\n'
doc += '{\\pard\\qc\\sa400\\fs22\\cf3 Software Project Training - 10-Day Intensive Individual Project (Topic 4)\\par}\n'
doc += '{\\pard\\qc\\sa100\\fs24 Student: Tasin Rahman\\par}\n'
doc += '{\\pard\\qc\\sa100\\fs24 Date: 2026-12-22\\par}\n'
doc += '{\\pard\\qc\\sa500\\fs20\\cf3 Java 21 | Spring Boot 3.5 | Vue 3 | MySQL 8 | Element Plus | Apache ECharts\\par}\n'
doc += pSmall('Note: this file is Word-compatible RTF saved with a .doc extension - it opens directly in Microsoft Word. Yellow boxes mark where to paste each screenshot (S1..S18); the appendix at the end lists every capture with step-by-step instructions.')
doc += '\\page\n'

// TOC
doc += h1('Table of Contents')
doc += p('1. Introduction  |  2. Technology Stack  |  3. System Architecture  |  4. Database Design  |  5. Roles & Permissions  |  6. Key Business Rules  |  7. REST API Reference  |  8. Security  |  9. Testing & Verification  |  10. Setup & Run  |  11. Change Requests  |  12. AI Usage Log  |  13. Defense Preparation  |  14. Screenshot Appendix')
doc += '\\page\n'

// 1. Introduction
doc += h1('1. Introduction')
doc += p('**What problem does it solve?** Student software teams coordinate over chat and spreadsheets; nobody can see who is doing what, what is late, or what the faculty advisor has reviewed. Project Kanban centralizes projects, Kanban tasks with automatic overdue detection, document archiving with advisor feedback, and live progress analytics in one platform.')
doc += p('**Main features:**')
;[
  'Accounts - registration, login (username or email), JWT sessions, rich profiles, profile pictures, privacy controls',
  'Social sign-in - Google / GitHub buttons that become live automatically when OAuth credentials are configured',
  'Projects - create (you become Team Leader), search, status tabs (Started / On Hold / Completed), grid & list views',
  'Team management - project-level roles, member search, leadership transfer, last-leader protection',
  'Kanban - To Do -> In Progress -> Completed with drag-and-drop, 7 filters, 2 sorts, automatic overdue badges',
  'Documents - upload/download with validation, categories, server-generated storage names, advisor feedback threads',
  'Analytics - completion rate, status doughnut, per-member workload bars, live dashboard aggregates',
  'Design - premium SaaS UI, light + dark mode, collapsible sidebar with project shortcuts, custom favicon'
].forEach((b) => (doc += bullet(b)))
doc += screenshot(1, 'Login page (light mode)', 'Log out first, then open http://localhost:3001/login. Capture the full split-screen: navy brand panel on the left, the login form with Google/GitHub/Apple buttons on the right.')
doc += '\\page\n'

// 2. Stack
doc += h1('2. Technology Stack')
doc += table(
  ['Layer', 'Technologies'],
  [
    ['Frontend', 'Vue 3 (Composition API), Vite, Vue Router, Pinia, Element Plus, Apache ECharts, Axios, vuedraggable, lucide-vue-next'],
    ['Backend', 'Java 21, Spring Boot 3.5, Spring Web / Data JPA / Security, JWT (jjwt), OAuth2 Client, Bean Validation, Lombok, springdoc (Swagger UI)'],
    ['Database', 'MySQL 8 (utf8mb4, foreign keys, indexes, CHECK constraints)'],
    ['Storage', 'Local filesystem (backend/uploads/, outside any public directory)'],
    ['Testing', 'JUnit 5 + Spring Boot Test + Mockito (H2 in MySQL mode) | Vitest + Vue Test Utils']
  ],
  [1440, 7200]
)

// 3. Architecture
doc += h1('3. System Architecture')
doc += p('Clean three-layer architecture (Spring Boot monolith + SPA frontend):')
doc += code(
  'Vue 3 SPA (Presentation)  --REST /api/v1 JSON-->  Spring Boot (Application)  --JPA/SQL-->  MySQL 8 + local filesystem (Data)\n' +
    '   Controller -> Service -> Repository          Security filter / DTOs / @RestControllerAdvice'
)
doc += p('Separation of concerns: controllers handle HTTP, services implement business rules and authorization inside transactions, repositories access data, entities model tables, DTOs are the API contract (entities are never serialized), mappers convert between them.')
doc += code(
  'backend/  com.projectkanban: config, controller, service, repository, entity, dto, mapper, security, exception, util\n' +
    'frontend/ src: views, components, layouts, services, stores, composables, utils | tests (Vitest)\n' +
    'database/ schema.sql, sample_data.sql, migrations/\n' +
    'docs/     requirements, design, diagrams, testing, defense preparation'
)

// 4. Database
doc += h1('4. Database Design')
doc += p('Six normalized tables (database/schema.sql). All tables use surrogate BIGINT AUTO_INCREMENT primary keys. Overdue is never stored - it is computed from (due_date < today AND status != COMPLETED).')
doc += table(
  ['Table', 'Purpose & key relationships'],
  [
    ['users', 'Accounts. BCrypt password_hash, profile + privacy fields, avatar_path. NO global role column.'],
    ['projects', 'A team project: name, dates, lifecycle status ACTIVE/COMPLETED/ARCHIVED, category, creator.'],
    ['project_members', 'The join table that IS the role system. UNIQUE(project_id, user_id); role = TEAM_LEADER/MEMBER/FACULTY_ADVISOR. One user can hold different roles in different projects.'],
    ['tasks', 'Kanban cards. FK project (CASCADE), assigned_to (SET NULL, nullable = unassigned), created_by. ENUM status TODO/IN_PROGRESS/COMPLETED, priority LOW/MEDIUM/HIGH/URGENT.'],
    ['documents', 'File metadata only - bytes live on disk under server-generated UUID names (no path traversal). FK project (CASCADE), uploaded_by.'],
    ['document_feedback', 'Advisor comments. FK document (CASCADE), advisor, and a denormalized project_id so the advisor check is one indexed lookup.']
  ],
  [2160, 6480]
)
doc += p('**Relationships:** projects 1-N project_members, tasks, documents; documents 1-N document_feedback. Deleting a project cascades members/tasks/documents/feedback and the physical files are removed first (ProjectService.delete).')
doc += pSmall('Tip: the Mermaid ER diagram lives in docs/diagrams/er-diagram.mmd - optionally export it as an image and paste it here as a bonus figure (not required).')

// 5. Roles
doc += h1('5. Roles & Permissions')
doc += table(
  ['Action', 'Team Leader', 'Member', 'Faculty Advisor'],
  [
    ['Create / edit / delete own project', 'Yes', 'No', 'No'],
    ['Add / remove members, assign roles', 'Yes', 'No', 'No'],
    ['Create / edit / delete / assign tasks', 'Yes', 'No', 'No'],
    ['Move ANY task on the board', 'Yes', 'No', 'No'],
    ['Move OWN assigned tasks', 'Yes', 'Yes', 'No'],
    ['View projects, board, tasks, statistics', 'Own projects', 'Own projects', 'Advised only'],
    ['Upload documents', 'Yes', 'Yes', 'No'],
    ['Download documents', 'Yes', 'Yes', 'Advised only'],
    ['Delete documents', 'Yes', 'No', 'No'],
    ['Post advisor feedback', 'No', 'No', 'Advised only'],
    ['Read feedback thread', 'Yes', 'Yes', 'Yes'],
    ['Edit own profile / password / privacy', 'Yes', 'Yes', 'Yes']
  ],
  [4320, 1440, 1440, 1440]
)
doc += p('Enforcement is server-side: PermissionService.requireParticipant returns 404 for outsiders (foreign projects stay invisible), requireLeader/requireLeaderOrMember/requireAdvisor return 403 for wrong roles. Frontend guards and hidden buttons are UX only.')

// 6. Business rules
doc += h1('6. Key Business Rules')
;[
  'Overdue = due_date < today AND status != COMPLETED, computed on every read (OverdueCalculator + the SQL twin in TaskRepository). Completing the task or extending the due date clears the badge automatically.',
  'A project can never lose its last Team Leader - demoting/removing the last leader returns 409; the transfer is "promote another member first" (ProjectMemberService).',
  'Project creation (decision D11): allowed for users who lead at least one project OR have no memberships yet - pure members/advisors get 403, so the rubric test "member cannot create a project" passes while new users can bootstrap.',
  'Assignees must be MEMBER or TEAM_LEADER of the project - never advisors or outsiders (TaskService.resolveAssignee).',
  'Duplicate membership and duplicate registration are rejected (409) by unique constraints + friendly messages.',
  'Email privacy: roster emails are hidden when the member disables them - enforced in the backend (MemberMapper), the owner always sees their own.',
  'Avatars are visible only to the user or people who share a project with them (UserService.getAvatar -> 404 otherwise).',
  'Every Kanban drag calls PATCH /tasks/{id}/status and persists in MySQL; on failure the board re-syncs from the server.'
].forEach((b) => (doc += bullet(b)))

// 7. API
doc += h1('7. REST API Reference')
doc += p('Base URL /api/v1. Auth: Authorization: Bearer <JWT>. Every error uses one JSON envelope {timestamp, status, error, message, path, fieldErrors}. 401 unauthenticated, 403 wrong role, 404 missing OR hidden from you, 400 invalid input, 409 duplicates.')
doc += table(
  ['Group', 'Endpoints', 'Who'],
  [
    ['Auth', 'POST /auth/register | POST /auth/login | POST /auth/logout | GET /auth/me | GET /auth/social-providers (public)', 'public / user'],
    ['Users', 'GET/PUT /users/me | PUT /users/me/password | GET /users/search?q= | POST/DELETE /users/me/avatar | GET /users/{id}/avatar', 'user / project-mates'],
    ['Projects', 'POST /projects | GET /projects | GET/PUT/DELETE /projects/{id}', 'leader (write) / participants (read)'],
    ['Members', 'GET/POST /projects/{id}/members | PUT/DELETE /projects/{id}/members/{membershipId}', 'leader (write) / participants (read)'],
    ['Tasks', 'POST /projects/{id}/tasks | GET /projects/{id}/tasks (filters + sort) | GET/PUT/DELETE /tasks/{id} | PATCH /tasks/{id}/status', 'leader / member (own status)'],
    ['Documents', 'POST /projects/{id}/documents (multipart) | GET /projects/{id}/documents?category= | GET /documents/{id} | GET /documents/{id}/download | DELETE /documents/{id}', 'leader+member upload / leader delete'],
    ['Feedback', 'POST /documents/{id}/feedback | GET /documents/{id}/feedback', 'advisor posts / participants read'],
    ['Statistics', 'GET /projects/{id}/statistics | .../task-status | .../member-workload | GET /dashboard/statistics', 'participants (scoped)'],
    ['OAuth2', 'GET /oauth2/authorization/{github|google} - exists only when the provider is configured', 'redirect flow']
  ],
  [1800, 5220, 1620]
)
doc += pSmall('Interactive reference: Swagger UI at http://localhost:8080/swagger-ui.html - see SCREENSHOT S18.')

// 8. Security
doc += h1('8. Security')
;[
  'Passwords: BCrypt only; hashes never leave the backend (AuthService.register).',
  'JWT: HS256 signed with an environment secret; the app refuses to start without a >=32-char JWT_SECRET; filter validates signature/expiry and loads the fresh user per request.',
  'Authorization: project-membership based, checked in the service layer on every endpoint (PermissionService).',
  'No information leaks: non-members get 404 for foreign projects/tasks/documents/avatars.',
  'Files: UUID storage names, extension whitelist + size caps enforced server-side, downloads stream through authorized endpoints only.',
  'CORS locked to the frontend origin; stack traces never reach clients (GlobalExceptionHandler).',
  'Secrets live in backend/.env.properties (gitignored); .env.example.properties documents the keys.',
  'Token storage decision: JWT in localStorage with Bearer header - trade-off documented in docs/design/DESIGN.md section 7.'
].forEach((b) => (doc += bullet(b)))

// 9. Testing
doc += h1('9. Testing & Verification')
doc += p('All results below were produced by actually executing the suites (docs/testing/TEST_REPORT.md).')
doc += table(
  ['Suite', 'Framework', 'Tests', 'Result'],
  [
    ['Backend integration + unit', 'JUnit 5, Spring Boot Test, MockMvc, H2 (MySQL mode)', '100', '[OK] 100/100'],
    ['Frontend unit', 'Vitest, Vue Test Utils, jsdom', '43', '[OK] 43/43'],
    ['Live end-to-end smoke', 'Real MySQL 8.0.46 through the frontend proxy', '12 checks', '[OK] 12/12']
  ],
  [3400, 3300, 700, 1240]
)
doc += h2('9.1 Backend coverage (by suite)')
doc += table(
  ['Suite', 'Cases', 'Covers'],
  [
    ['AuthIntegrationTest', '28', 'Registration (incl. duplicates 409, password policy), login, JWT-protected endpoints, profile incl. extended fields + privacy, password change, user search, social providers, OAuth account creation/linking'],
    ['ProjectIntegrationTest', '22', 'Creation rule, advisor assignment, member management, last-leader protection, roster email privacy, cascading delete, 404/403 matrix'],
    ['TaskIntegrationTest', '21', 'Task CRUD, assignment rules, member own-task-only moves (persisted in DB), all filters/sorts, the FOUR mandatory overdue cases'],
    ['DocumentIntegrationTest', '13', 'Upload validation (type/size/empty), exact-byte download, authorization, physical file cleanup, advisor feedback permissions'],
    ['StatisticsIntegrationTest', '7', 'Completion rate exact values, distribution, workload incl. overdue, empty projects, role-based scoping'],
    ['AvatarIntegrationTest', '4', 'Upload/serve/replace/delete, project-mate-only visibility, no-store headers'],
    ['JwtServiceTest', '5', 'Round-trip, tampered/expired/wrong-secret tokens, secret enforcement']
  ],
  [2400, 700, 5540]
)
doc += h2('9.2 Frontend coverage')
doc += p('43 tests across 8 files: kanban constants, date formatting, auth store lifecycle, theme toggle, sidebar navigation (incl. profile chip + logout), project list (filters, tabs, view toggle, creation rule), avatar fallback + global reload, auth pages (social buttons, setup dialog, OAuth callback).')
doc += h2('9.3 Live smoke matrix (real MySQL)')
doc += table(
  ['#', 'Check', 'Result'],
  [
    ['1', 'Request without token -> 401', 'PASS'],
    ['2', 'Login as teamleader -> 200 + JWT', 'PASS'],
    ['3', 'Same user holds leader + member roles in different projects', 'PASS'],
    ['4', 'Overdue task flagged with day count on live data', 'PASS'],
    ['5', 'Dashboard aggregates (7 projects, 31 tasks, 48.4%)', 'PASS'],
    ['6', 'Member moves another member\'s task -> 403', 'PASS'],
    ['7', 'Member moves own task -> 200, persisted', 'PASS'],
    ['8', 'New user reads a foreign project -> 404 (no leak)', 'PASS'],
    ['9', 'Advisor uploads a document -> 403', 'PASS'],
    ['10', 'Upload -> download (bytes match) -> feedback -> delete', 'PASS'],
    ['11', 'CORS preflight for localhost:3001', 'PASS'],
    ['12', 'Privacy: hidden email + project-mate-only avatars', 'PASS']
  ],
  [600, 5900, 2140]
)
doc += h2('9.4 Bugs found and fixed during development')
;[
  'Project deletion 409: H2 test DDL lacked ON DELETE CASCADE -> @OnDelete annotations matching schema.sql.',
  'Sample data violated our own CHECK constraint (due < start) -> fixed dates; the DB checks did their job.',
  '500s after a mapper signature change -> updated all call sites (regression caught by tests).',
  'JsonPath returns lists for filtered paths -> assertion adjusted to contains(nullValue()).',
  'Tests read internal storagePath from API responses -> tests now read the entity.',
  'Sidebar profile chip click swallowed by nested tooltip/dropdown (user-reported) -> plain button to Settings.',
  'Avatars stuck on initials after upload (user-reported) -> global avatar version reloads all avatars.',
  'Empty OAuth repository crashed startup -> no-op repository when no providers are configured.',
  'A migration aborted on duplicate derived columns -> rewritten name-based and duplicate-safe.'
].forEach((b, i) => (doc += num(i + 1, b)))

// 10. Setup
doc += h1('10. Setup & Run')
doc += h2('10.1 Prerequisites')
doc += table(
  ['Tool', 'Version'],
  [
    ['JDK', '21'],
    ['Maven', '3.9+'],
    ['Node.js', '18+ (developed on 22)'],
    ['MySQL Server', '8.x (developed on 8.0.46)']
  ],
  [2160, 6480]
)
doc += h2('10.2 Database (one-time)')
doc += code('mysql -u root -p < database/schema.sql\nmysql -u root -p < database/sample_data.sql')
doc += p('Existing databases: apply database/migrations/ in order instead of sample data.')
doc += h2('10.3 Backend configuration')
doc += p('Copy backend/.env.example.properties to backend/.env.properties and set DB_PASSWORD + a JWT_SECRET of at least 32 characters. Optional: GITHUB_CLIENT_ID/SECRET and GOOGLE_CLIENT_ID/SECRET enable the social buttons.')
doc += h2('10.4 Run')
doc += code('mvn -f backend/pom.xml spring-boot:run     # backend: http://localhost:8080 (Swagger /swagger-ui.html)\ncd frontend && npm install && npm run dev   # frontend: http://localhost:3001')
doc += h2('10.5 Demo accounts (development only)')
doc += table(
  ['Username', 'Password', 'Role example'],
  [
    ['teamleader', 'Team@123', 'Team Leader of five projects, Member of the Campus Event app'],
    ['sarah', 'Member@123', 'Member of several projects, Team Leader of the Campus Event app'],
    ['omar', 'Member@123', 'Member of several projects'],
    ['advisor', 'Advisor@123', 'Faculty Advisor of five projects']
  ],
  [2160, 2160, 4320]
)
doc += p('Sample data: 6 projects across all statuses, 31 tasks with CURDATE()-based dates (the overdue demo works on any day), all four priorities.')
doc += h2('10.6 Troubleshooting')
doc += table(
  ['Symptom', 'Fix'],
  [
    ['"Cannot reach the server" on login/dashboard', 'The backend is not running - start it and wait for "Started ProjectKanbanApplication".'],
    ['Backend fails with JWT_SECRET message', 'Create backend/.env.properties with a >=32-char JWT_SECRET.'],
    ['Backend fails with a database error', 'MySQL service down or wrong DB_PASSWORD in .env.properties.'],
    ['Port 8080 already in use', 'netstat -ano | findstr :8080 then taskkill /PID <pid> /F.'],
    ['Upload rejected', 'Whitelist: pdf/doc/docx/xls/xlsx/ppt/pptx/txt/md/zip/png/jpg/jpeg, max 10 MB (avatars png/jpg/jpeg, 2 MB).'],
    ['Cannot drag a card', 'Members can only move tasks assigned to themselves.'],
    ['Charts empty', 'The project has no tasks yet.'],
    ['Favicon looks old', 'Hard-refresh (Ctrl+Shift+R) - browsers cache favicons.'],
    ['Social buttons show a setup dialog', 'Expected without provider credentials - the dialog lists the exact enable steps.']
  ],
  [3600, 5040]
)

// 11. Change requests
doc += h1('11. Change Requests (user-driven, documented in docs/requirements/CHANGE_REQUEST.md)')
;[
  'CR-1: Futuristic design system + dark/light mode + extended profile fields + port 3001.',
  'CR-2: Premium SaaS redesign (Linear/Notion-inspired) with validated semantic palette.',
  'CR-3: Sidebar upgrade (lucide icons, collapsible rail, project shortcuts) + Settings page (Personal/Privacy/Security/Help) with a real privacy toggle.',
  'CR-4: Profile pictures with project-mate-only visibility + global avatar reload.',
  'CR-5: Premium split-screen auth pages + real Google/GitHub OAuth hooks with honest disabled-state dialogs.',
  'Branding: Project Kanban favicon set (SVG/PNG/ICO) and browser title.',
  'Data: demo dataset expanded to 6 projects across all statuses (31 tasks, 2 overdue).'
].forEach((b) => (doc += bullet(b)))

// 12. AI usage log
doc += h1('12. AI Usage Log (summary - full version in docs/AI_USAGE_LOG.md)')
doc += p('**Tools:** Claude Code (Anthropic CLI agent) was the primary development assistant; no other AI code tools were used.')
doc += p('**Modules assisted:** the entire codebase was written with AI assistance and then executed, tested and verified by running it - backend (auth, projects, members, tasks, documents, feedback, statistics, avatars, OAuth), frontend (views, design system, charts, tests), database scripts and documentation. Requirements interpretation and grading-relevant decisions were confirmed by the student (e.g. the project-creation rule).')
doc += p('**Real AI-generated bugs (all fixed):** see section 9.4 above - nine concrete bugs with root causes and regression fixes, including two reported by the student during browser testing (sidebar click, avatar refresh).')
doc += p('**Verification:** every fix went through reproduce -> root-cause -> fix -> regression test -> full suite -> live MySQL check. Final state: 100/100 backend tests, 43/43 frontend tests, production builds green, 12/12 live smoke checks.')
doc += pSmall('[STUDENT: add 2-3 sentences here about which flows you personally clicked through and any issues you found yourself.]')

// 13. Defense prep
doc += h1('13. Defense Preparation (summary - full Q&A in docs/FINAL_DEFENSE_PREPARATION.md)')
doc += h2('13.1 Likely questions and where the answers live in the code')
;[
  'How does JWT auth work? - SecurityConfig + JwtAuthenticationFilter + JwtService (sign/verify, env secret).',
  'How are passwords stored? - BCrypt via PasswordEncoder in AuthService.register.',
  'How is project authorization enforced? - PermissionService (requireParticipant/Leader/LeaderOrMember/Advisor) called by every service.',
  'How do you stop unauthorized downloads? - DocumentService.download: no public URL, participant check, UUID storage names.',
  'How does overdue detection work? - OverdueCalculator (Java) + the SQL twin in TaskRepository; four test cases.',
  'How is completion rate calculated? - TaskStatisticsHelper (completed/total x 100, zero-task safe).',
  'How would you add a task priority? - entity enum + schema.sql/migration + constants.js + form option + tests.',
  'How would you debug a 403? - reproduce in Swagger, trace controller -> service -> PermissionService, check the membership row in MySQL.'
].forEach((b) => (doc += bullet(b)))
doc += h2('13.2 Live demo script (3-5 minutes)')
;[
  'Login as teamleader (30 s): point out sidebar, dashboard aggregates, dark-mode toggle.',
  'Projects (45 s): status tabs, search "library", grid <-> list, open University Project Management System.',
  'Kanban + overdue (60 s): show the overdue badge, drag the card to Completed (badge disappears, persisted), drag back.',
  'Team & roles (45 s): role dropdown, email privacy column, try demoting yourself -> 409 with a friendly message.',
  'Documents + feedback (60 s): upload docs/samples/requirement-specification-sample.md, download it, log in as advisor and post feedback, show the thread as teamleader.',
  'Analytics (30 s): doughnut, workload bars, workload table - all live data.'
].forEach((b, i) => (doc += num(i + 1, b)))
doc += h2('13.3 Code walkthrough script (2-3 minutes)')
;[
  'The stack in one screen: backend package layout + frontend/src.',
  'Auth in 3 files: SecurityConfig, JwtAuthenticationFilter, JwtService.',
  'One vertical slice: TaskController.changeStatus -> TaskService.changeStatus (the permission logic) -> TaskRepository -> MySQL; and KanbanBoard.onMove -> task.service.js on the frontend.',
  'The overdue rule: OverdueCalculator + the four-case test in TaskIntegrationTest.',
  'One security highlight: DocumentService.download + FileStorageService (UUID names, no public path) or UserService.getAvatar.'
].forEach((b, i) => (doc += num(i + 1, b)))

// 14. Screenshot appendix
doc += h1('14. Screenshot Appendix')
doc += p('Paste each capture at its yellow placeholder in the text above (the same number appears in the appendix). Capture at 1280x800 or larger, light mode unless noted, browser DevTools closed, and make sure the date/time in the OS clock is visible if the instructor wants evidence of live use.')
const SHOTS = [
  ['S1', 'Login page (light mode)', 'Open http://localhost:3001/login (log out first). Split-screen: navy brand panel with headline + feature list on the left; Google/GitHub/Apple buttons and the email form on the right.'],
  ['S2', 'Login page (dark mode)', 'Same page with dark mode enabled (toggle after logging in once, or keep the browser theme). Proves the theme system works on auth pages too.'],
  ['S3', 'Register page', 'http://localhost:3001/register - social buttons + full registration form with validation hints.'],
  ['S4', 'Dashboard', 'Log in as teamleader / Team@123. Stat tiles (7 projects, 31 tasks, 2 overdue), completion bar, status doughnut, project progress list.'],
  ['S5', 'My Projects - grid view', 'Projects page, "All" tab active, search bar visible, card grid showing statuses Started / Completed / On Hold.'],
  ['S6', 'My Projects - list view + filter', 'Same page with the list toggle active and the "Completed" tab selected (shows 2 finished projects).'],
  ['S7', 'Project detail - Overview', 'Open University Project Management System. Header with status chip, completion strip (deadline, team), member chips with roles.'],
  ['S8', 'Kanban board with overdue badge', 'Kanban tab: three columns; "Testing and Bug Fixing" shows the red overdue badge with the day count. Filters bar visible on top.'],
  ['S9', 'Kanban after a drag', 'Drag "Testing and Bug Fixing" into Completed - badge gone. (Optionally show it mid-drag with the ghost card.)'],
  ['S10', 'Task dialog', 'Click "+ New" (Team Leader) or a card - the create/edit dialog with title, assignee, dates and priority.'],
  ['S11', 'Team tab', 'Team tab: add-member search box, member table with avatars, email column (privacy-aware) and role dropdowns.'],
  ['S12', 'Documents tab', 'Documents tab: upload button + category filter + document table. Open the upload dialog (drag area + category select) in the same capture.'],
  ['S13', 'Document details with advisor feedback', 'Upload docs/samples/requirement-specification-sample.md, then log in as advisor / Advisor@123, open the document and post feedback. Capture the metadata + feedback thread.'],
  ['S14', 'Analytics tab', 'Analytics tab: stat tiles, status doughnut, workload stacked bars, workload table.'],
  ['S15', 'Settings - Personal', 'Click your avatar in the sidebar -> Settings -> Personal: profile picture with Upload/Remove, identity card, personal details form.'],
  ['S16', 'Settings - Privacy & Security', 'Privacy tab (email-visibility toggle with live state) and Security tab (password form + session info).'],
  ['S17', 'Sidebar collapsed + dark mode (bonus)', 'Click the panel toggle to collapse the sidebar to the icon rail, dark mode on, tooltip visible on hover.'],
  ['S18', 'Swagger UI (bonus)', 'http://localhost:8080/swagger-ui.html - the full API list with the Authorize button.']
]
for (const [id, title, how] of SHOTS) {
  doc += screenshot(id, title, how)
}

doc += p('This document was generated from the repository docs (README.md, docs/design/DESIGN.md, docs/requirements/REQUIREMENTS.md, docs/testing/TEST_REPORT.md, docs/API_DOCUMENTATION.md, docs/AI_USAGE_LOG.md, docs/FINAL_DEFENSE_PREPARATION.md) - the repository remains the source of truth. Regenerate with: node scripts/generate-final-doc.mjs')
doc += '}\n'

writeFileSync(OUT, doc)
console.log('Wrote', OUT, '(' + (doc.length / 1024).toFixed(1) + ' KB)')
