-- ============================================================================
--  Project Collaboration & Progress Kanban System
--  Schema for MySQL 8.x
--  Usage: mysql -u root -p < schema.sql
--  (or run the whole file in MySQL Workbench)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS project_kanban
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE project_kanban;

-- ----------------------------------------------------------------------------
-- 1. USERS — system accounts. No global role column: project-level roles live
--    in project_members.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  full_name     VARCHAR(100)  NOT NULL,
  username      VARCHAR(50)   NOT NULL,
  email         VARCHAR(120)  NOT NULL,
  password_hash VARCHAR(100)  NOT NULL,
  phone         VARCHAR(30)   NULL,
  job_title     VARCHAR(100)  NULL,
  department    VARCHAR(100)  NULL,
  location      VARCHAR(100)  NULL,
  bio           TEXT          NULL,
  github_url    VARCHAR(255)  NULL,
  linkedin_url  VARCHAR(255)  NULL,
  show_email    TINYINT(1)    NOT NULL DEFAULT 1,
  avatar_path   VARCHAR(255)  NULL,
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email)
) ENGINE = InnoDB;

-- ----------------------------------------------------------------------------
-- 2. PROJECTS — a team's project and its lifecycle status.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS projects (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name        VARCHAR(150)  NOT NULL,
  description TEXT          NULL,
  start_date  DATE          NOT NULL,
  deadline    DATE          NOT NULL,
  status      ENUM('ACTIVE','COMPLETED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  category    VARCHAR(80)   NULL,
  created_by  BIGINT UNSIGNED NOT NULL,
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_projects_status (status),
  KEY idx_projects_created_by (created_by),
  CONSTRAINT fk_projects_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT chk_projects_dates CHECK (deadline >= start_date)
) ENGINE = InnoDB;

-- ----------------------------------------------------------------------------
-- 3. PROJECT_MEMBERS — join table implementing project-level roles.
--    UNIQUE(project_id, user_id) prevents duplicate memberships.
--    A user may hold different roles in different projects.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS project_members (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  project_id BIGINT UNSIGNED NOT NULL,
  user_id    BIGINT UNSIGNED NOT NULL,
  role       ENUM('TEAM_LEADER','MEMBER','FACULTY_ADVISOR') NOT NULL,
  joined_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_members_project_user (project_id, user_id),
  KEY idx_project_members_user (user_id),
  CONSTRAINT fk_project_members_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
  CONSTRAINT fk_project_members_user    FOREIGN KEY (user_id)    REFERENCES users (id)    ON DELETE CASCADE
) ENGINE = InnoDB;

-- ----------------------------------------------------------------------------
-- 4. TASKS — Kanban cards. Overdue is NEVER stored: it is computed from
--    (due_date < CURRENT_DATE AND status <> 'COMPLETED').
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tasks (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  project_id  BIGINT UNSIGNED NOT NULL,
  title       VARCHAR(200)  NOT NULL,
  description TEXT          NULL,
  assigned_to BIGINT UNSIGNED NULL,            -- NULL = unassigned
  created_by  BIGINT UNSIGNED NOT NULL,
  start_date  DATE NULL,
  due_date    DATE NULL,
  status      ENUM('TODO','IN_PROGRESS','COMPLETED') NOT NULL DEFAULT 'TODO',
  priority    ENUM('LOW','MEDIUM','HIGH','URGENT')   NOT NULL DEFAULT 'MEDIUM',
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_tasks_project_status (project_id, status),
  KEY idx_tasks_assigned_to (assigned_to),
  KEY idx_tasks_due_date (due_date),
  CONSTRAINT fk_tasks_project    FOREIGN KEY (project_id)  REFERENCES projects (id) ON DELETE CASCADE,
  CONSTRAINT fk_tasks_assigned_to FOREIGN KEY (assigned_to) REFERENCES users (id)   ON DELETE SET NULL,
  CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by)  REFERENCES users (id)   ON DELETE RESTRICT,
  CONSTRAINT chk_tasks_dates CHECK (due_date IS NULL OR start_date IS NULL OR due_date >= start_date)
) ENGINE = InnoDB;

-- ----------------------------------------------------------------------------
-- 5. DOCUMENTS — metadata for archived files. Physical bytes live on the
--    local filesystem under a server-generated stored_filename (UUID).
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS documents (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  project_id        BIGINT UNSIGNED NOT NULL,
  uploaded_by       BIGINT UNSIGNED NOT NULL,
  original_filename VARCHAR(255)  NOT NULL,
  stored_filename   VARCHAR(255)  NOT NULL,
  storage_path      VARCHAR(500)  NOT NULL,
  category          ENUM('REQUIREMENT_SPECIFICATION','DESIGN_DOCUMENT','TEST_REPORT',
                         'PROJECT_REPORT','PRESENTATION','OTHER') NOT NULL DEFAULT 'OTHER',
  file_extension    VARCHAR(20)   NOT NULL,
  file_size         BIGINT UNSIGNED NOT NULL,
  description       VARCHAR(1000) NULL,
  uploaded_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_documents_stored_filename (stored_filename),
  KEY idx_documents_project (project_id),
  KEY idx_documents_uploaded_by (uploaded_by),
  CONSTRAINT fk_documents_project     FOREIGN KEY (project_id)  REFERENCES projects (id) ON DELETE CASCADE,
  CONSTRAINT fk_documents_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id)    ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ----------------------------------------------------------------------------
-- 6. DOCUMENT_FEEDBACK — faculty advisor review comments on documents.
--    project_id is denormalized deliberately: it makes the advisor-authorization
--    query (is this advisor assigned to the document's project?) a single
--    indexed lookup and mirrors the project the document belongs to.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS document_feedback (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  document_id BIGINT UNSIGNED NOT NULL,
  advisor_id  BIGINT UNSIGNED NOT NULL,
  project_id  BIGINT UNSIGNED NOT NULL,
  comment     TEXT NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_feedback_document (document_id),
  KEY idx_feedback_project (project_id),
  KEY idx_feedback_advisor (advisor_id),
  CONSTRAINT fk_feedback_document FOREIGN KEY (document_id) REFERENCES documents (id) ON DELETE CASCADE,
  CONSTRAINT fk_feedback_advisor  FOREIGN KEY (advisor_id)  REFERENCES users (id)     ON DELETE RESTRICT,
  CONSTRAINT fk_feedback_project  FOREIGN KEY (project_id)  REFERENCES projects (id)  ON DELETE CASCADE
) ENGINE = InnoDB;
