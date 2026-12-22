# Bug Report Template
## For the Day 8 peer-testing (bug bash) session

Copy this template into a GitHub Issue on the project repository. Fill every field —
reproducible reports are what makes the bug bash useful.

---

### Issue title

`[Bug] <short summary, e.g. "Member can see another project's statistics">`

### Description

_What happened, in one or two sentences._

### Steps to reproduce

1. Log in as `<username>` (`<password>`)
2. Go to `<page / URL>`
3. Click `<button / action>`
4. …

### Expected result

_What should have happened._

### Actual result

_What actually happened (exact error message if any)._

### Severity

- [ ] **Critical** — data loss, security issue, crash
- [ ] **Major** — a feature is unusable
- [ ] **Minor** — cosmetic or edge case

### Screenshot / video

_Attach a screenshot or short screen recording._

### Environment

- Browser + version: (e.g. Chrome 131, Edge 131)
- OS: (e.g. Windows 11)
- Frontend URL: `http://localhost:3001`
- Backend URL: `http://localhost:8080`
- Date & time:

---

## Example (filled in)

**Issue title:** `[Bug] Overdue badge still shows after completing the task`

**Description:** After dragging an overdue task to Completed, the red badge remains until the page is refreshed.

**Steps to reproduce:**
1. Log in as `teamleader` (`Team@123`)
2. Open *University Project Management System* → Kanban Board
3. Drag "Testing and Bug Fixing" (overdue) to Completed

**Expected result:** The badge disappears immediately.

**Actual result:** The badge stays visible; a refresh fixes it.

**Severity:** [ ] Critical · [x] Major · [ ] Minor

**Environment:** Chrome 131 · Windows 11 · localhost:3001 / localhost:8080 · 2026-12-22

---

### For the owner (Day 9)

- Reproduce the issue exactly as written.
- Root-cause it (server log at the backend console, browser DevTools → Network).
- Fix, add a regression test, and close the issue with a comment explaining the cause and the fix commit.
