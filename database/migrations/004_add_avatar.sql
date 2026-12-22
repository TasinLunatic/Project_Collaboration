-- ============================================================================
--  Migration 004 — Change Request 4: profile pictures (run ONCE)
--  users.avatar_path stores the relative path of the profile picture under
--  uploads/avatars/ (files are served through an authorized endpoint).
-- ============================================================================
USE project_kanban;

ALTER TABLE users
  ADD COLUMN avatar_path VARCHAR(255) NULL AFTER show_email;
