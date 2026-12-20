# Database Setup

The application uses **MySQL 8.x**. Two scripts are provided:

| File | Purpose |
|---|---|
| `schema.sql` | Creates the `project_kanban` database and all 6 tables (idempotent — safe to re-run) |
| `sample_data.sql` | Loads demo accounts, 2 projects, memberships and 13 tasks (run **after** `schema.sql`) |

## Option A — MySQL Workbench (recommended)

1. Open MySQL Workbench and connect to your local MySQL 8 server.
2. Open `database/schema.sql` and execute it (⚡ icon).
3. Open `database/sample_data.sql` and execute it.
4. Refresh schemas — you should see the `project_kanban` database with 6 tables.

## Option B — Command line

```bash
"C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe" -u root -p < database/schema.sql
"C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe" -u root -p < database/sample_data.sql
```

(Adjust the path if your MySQL installs elsewhere. If `mysql` is on your PATH, just use `mysql -u root -p`.)

## What the sample data contains

| Item | Details |
|---|---|
| Accounts | `teamleader` (Team@123) · `sarah` (Member@123) · `omar` (Member@123) · `advisor` (Advisor@123) — **development-only credentials** |
| Projects | *University Project Management System* (ACTIVE) and *Campus Event Management App* (ACTIVE) |
| Roles | Tasin leads P1 but is a Member of P2; Sarah leads P2 — demonstrates per-project roles |
| Tasks | All three statuses, all four priorities, one **overdue** incomplete task, completed tasks with past due dates (correctly not overdue), one unassigned task |
| Task dates | Generated with `CURDATE()` offsets, so the overdue demo works on **any** day the script is run |
| Documents | Deliberately **not** seeded (they reference physical files). Upload the examples in `docs/samples/` through the UI, then post advisor feedback — this demos the real workflow |

## Notes

- Passwords are stored as **BCrypt hashes** (cost 10). Plaintext never enters the database.
- The unique key `(project_id, user_id)` on `project_members` guarantees no duplicate memberships.
- "Overdue" is never stored — it is computed from `due_date < CURRENT_DATE AND status <> 'COMPLETED'`.
