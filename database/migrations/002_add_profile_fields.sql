-- ============================================================================
--  Migration 002 — Change Request 1: extended profile fields (run ONCE)
--  For databases created before this change (fresh installs get the columns
--  from schema.sql directly).
-- ============================================================================
USE project_kanban;

ALTER TABLE users
  ADD COLUMN phone        VARCHAR(30)  NULL AFTER email,
  ADD COLUMN job_title    VARCHAR(100) NULL AFTER phone,
  ADD COLUMN department   VARCHAR(100) NULL AFTER job_title,
  ADD COLUMN location     VARCHAR(100) NULL AFTER department,
  ADD COLUMN bio          TEXT         NULL AFTER location,
  ADD COLUMN github_url   VARCHAR(255) NULL AFTER bio,
  ADD COLUMN linkedin_url VARCHAR(255) NULL AFTER github_url;
