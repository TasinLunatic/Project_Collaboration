-- ============================================================================
--  Migration 003 — Change Request 3: privacy setting (run ONCE)
--  users.show_email controls whether teammates see the user's email in
--  project rosters. Default 1 (visible).
-- ============================================================================
USE project_kanban;

ALTER TABLE users
  ADD COLUMN show_email TINYINT(1) NOT NULL DEFAULT 1 AFTER linkedin_url;
