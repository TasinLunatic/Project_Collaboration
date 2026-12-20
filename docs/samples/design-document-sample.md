# Design Document — University Project Management System (Sample)

> Sample document for demonstrating the document-archiving feature.
> Upload this from the `teamleader` or `omar` account with category
> **DESIGN_DOCUMENT**.

## 1. Architecture

Three-layer monolith:

- **Presentation:** Vue 3 SPA (Element Plus, Pinia, ECharts).
- **Application:** Spring Boot REST API with JWT security.
- **Data:** MySQL 8 for structured data, local filesystem for documents.

## 2. Database tables

| Table | Purpose |
|---|---|
| users | Accounts (BCrypt password hashes) |
| projects | Project lifecycle and metadata |
| project_members | Project-level roles (unique per project+user) |
| tasks | Kanban cards; overdue is computed, not stored |
| documents | File metadata; bytes live on the filesystem |
| document_feedback | Advisor review comments |

## 3. Key decisions

- Roles are **per project**, so one user can lead one project and join another.
- Overdue = `due_date < today AND status != COMPLETED`, recalculated live.
- Files get server-generated UUID names; user filenames are never trusted.
