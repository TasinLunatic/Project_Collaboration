-- ============================================================================
--  Project Collaboration & Progress Kanban System
--  SAMPLE DATA — development/demonstration only
--  Usage: mysql -u root -p < sample_data.sql   (after schema.sql)
--
--  DEMO ACCOUNTS (development-only credentials, safe to share in a demo):
--    username      password       role example
--    teamleader    Team@123       Team Leader of Project 1, Member of Project 2
--    sarah         Member@123     Member of Project 1, Team Leader of Project 2
--    omar          Member@123     Member of both projects
--    advisor       Advisor@123    Faculty Advisor of both projects
--
--  Passwords below are BCrypt hashes (cost 10) of the passwords above.
--
--  Task dates use CURDATE() offsets, so the dataset always contains:
--    * tasks in all three statuses, multiple priorities,
--    * at least one genuinely OVERDUE incomplete task,
--    * completed tasks with past due dates (correctly NOT overdue),
--    * an unassigned task,
--    * the same user with different roles in different projects.
-- ============================================================================

USE project_kanban;

-- ----------------------------------------------------------------------------
-- Users
-- ----------------------------------------------------------------------------
INSERT INTO users (id, full_name, username, email, password_hash) VALUES
  (1, 'Tasin Rahman',  'teamleader', 'tasin.rahman@example.com',  '$2b$10$qMkTXKaXid.CJ8yOTe70SuDr.Q70oTQePVUhnCJ7SOvzSDV.AtNlO'),
  (2, 'Sarah Ahmed',   'sarah',      'sarah.ahmed@example.com',   '$2b$10$PKqFxrpU3fVIT47x407/eumzYidM5EJe3M.xTXA/xlAsdVOSCC6p.'),
  (3, 'Omar Hossain',  'omar',       'omar.hossain@example.com',  '$2b$10$PKqFxrpU3fVIT47x407/eumzYidM5EJe3M.xTXA/xlAsdVOSCC6p.'),
  (4, 'Prof. John Miller', 'advisor', 'john.miller@example.com',  '$2b$10$mtF34ob.iJkyG809dEd7c.8VveJ/MXllPyWIsyBtS2DwADTrmWy72');

-- ----------------------------------------------------------------------------
-- Projects
-- ----------------------------------------------------------------------------
INSERT INTO projects (id, name, description, start_date, deadline, status, category, created_by) VALUES
  (1, 'University Project Management System',
      'A collaborative software development project for managing team responsibilities, development tasks, project documents, and faculty supervision. Built with Spring Boot, Vue 3 and MySQL.',
      DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), 'ACTIVE', 'Web Application', 1),
  (2, 'Campus Event Management App',
      'A mobile-friendly platform for organizing campus events: venue booking, registration, and QR check-in.',
      DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 'ACTIVE', 'Mobile & Web', 2);

-- ----------------------------------------------------------------------------
-- Project memberships (project-level roles)
-- ----------------------------------------------------------------------------
INSERT INTO project_members (project_id, user_id, role) VALUES
  -- Project 1: Tasin leads, Sarah & Omar are members, Prof. Miller advises
  (1, 1, 'TEAM_LEADER'),
  (1, 2, 'MEMBER'),
  (1, 3, 'MEMBER'),
  (1, 4, 'FACULTY_ADVISOR'),
  -- Project 2: Sarah leads, Tasin is a MEMBER (different role per project!)
  (2, 2, 'TEAM_LEADER'),
  (2, 1, 'MEMBER'),
  (2, 3, 'MEMBER'),
  (2, 4, 'FACULTY_ADVISOR');

-- ----------------------------------------------------------------------------
-- Tasks — Project 1 (created by the leader, id 1)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (1, 'Requirement Analysis',       'Collect and document functional and non-functional requirements.', 2, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'COMPLETED',   'HIGH'),
  (1, 'Database Design',            'Design the ER model, tables, indexes and constraints for MySQL.',    3, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'COMPLETED',   'HIGH'),
  (1, 'Authentication Implementation', 'Register/login with JWT, BCrypt and role guards.',               3, 1, DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY),  'COMPLETED',   'MEDIUM'),
  (1, 'Backend API Development',    'REST APIs for projects, tasks and documents with validation.',      3, 1, DATE_SUB(CURDATE(), INTERVAL 9 DAY),  DATE_ADD(CURDATE(), INTERVAL 3 DAY),  'IN_PROGRESS', 'URGENT'),
  (1, 'Frontend Development',       'Vue 3 + Element Plus pages: dashboard, kanban board, documents.',    2, 1, DATE_SUB(CURDATE(), INTERVAL 7 DAY),  DATE_ADD(CURDATE(), INTERVAL 5 DAY),  'IN_PROGRESS', 'HIGH'),
  (1, 'Testing and Bug Fixing',     'Write and execute the test suites and fix reported issues.',         2, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY),  DATE_SUB(CURDATE(), INTERVAL 2 DAY),  'TODO',        'MEDIUM'),
  (1, 'Final Documentation',        'README, test report and defense materials.',                         3, 1, DATE_ADD(CURDATE(), INTERVAL 8 DAY),  DATE_ADD(CURDATE(), INTERVAL 10 DAY), 'TODO',        'MEDIUM'),
  (1, 'UI Polish and Styling',      'Apply the design system, empty states and responsive layout.',       2, 1, DATE_ADD(CURDATE(), INTERVAL 3 DAY),  DATE_ADD(CURDATE(), INTERVAL 7 DAY),  'TODO',        'LOW'),
  (1, 'Sprint Demo Preparation',    'Prepare demo data and rehearsal script for the sprint demo.',        NULL, 1, DATE_ADD(CURDATE(), INTERVAL 9 DAY), DATE_ADD(CURDATE(), INTERVAL 12 DAY), 'TODO',        'MEDIUM');

-- ----------------------------------------------------------------------------
-- Tasks — Project 2 (created by the leader, id 2)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (2, 'Landing Page Design',       'Design the marketing landing page for the event app.',          1, 2, DATE_SUB(CURDATE(), INTERVAL 4 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'COMPLETED',   'LOW'),
  (2, 'Venue Booking Module',      'Implement venue CRUD with availability calendar.',               1, 2, DATE_SUB(CURDATE(), INTERVAL 3 DAY), DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'IN_PROGRESS', 'HIGH'),
  (2, 'Event Registration Flow',   'Registration form, capacity limits and confirmation email.',     3, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 8 DAY), 'TODO',        'MEDIUM'),
  (2, 'QR Check-in Research',      'Evaluate QR check-in libraries and pick one.',                   NULL, 2, DATE_ADD(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'TODO',        'LOW');

-- ----------------------------------------------------------------------------
-- Documents & feedback
-- Intentionally NOT seeded here: document rows reference physical files on
-- disk. During the demo, upload the example files from docs/samples/ through
-- the UI (Team Leader or Member), then post advisor feedback from the advisor
-- account. This also demonstrates the real upload/download/feedback workflow.
-- ----------------------------------------------------------------------------
