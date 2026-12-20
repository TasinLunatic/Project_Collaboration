# Test Report — University Project Management System (Sample)

> Sample document for demonstrating the document-archiving feature.
> Upload this from the `teamleader` or `sarah` account with category
> **TEST_REPORT**.

## 1. Scope

Backend: JUnit 5 + Spring Boot Test (H2 in MySQL mode), Mockito.
Frontend: Vitest + Vue Test Utils.

## 2. Results summary

| Area | Cases | Passed |
|---|---|---|
| Authentication | 5 | 5 |
| Projects & membership | 6 | 6 |
| Tasks & Kanban status | 7 | 7 |
| Overdue detection | 4 | 4 |
| Documents | 5 | 5 |
| Advisor feedback | 3 | 3 |
| Analytics | 4 | 4 |

## 3. Notable edge cases verified

- Member cannot change another member's task status (403).
- Completing an overdue task clears its overdue flag.
- Duplicate membership and duplicate registration are rejected (409).
- Unauthorized document download is blocked (403/404).
