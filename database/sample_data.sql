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
--    * the same user with different roles in different projects,
--    * 6 demo projects: ongoing (ACTIVE), finished (COMPLETED) and
--      one parked (ARCHIVED = "On Hold" in the UI).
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
      DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 'ACTIVE', 'Mobile & Web', 2),
  (3, 'Library Seat Booking System',
      'A campus service that lets students reserve library seats in real time with a live availability map.',
      DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'COMPLETED', 'Campus Services', 1),
  (4, 'AI-Powered Course FAQ Assistant',
      'A retrieval-based assistant that answers student questions from course materials and past Q&A.',
      DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_ADD(CURDATE(), INTERVAL 25 DAY), 'ACTIVE', 'AI / Research', 1),
  (5, 'Smart Attendance Tracker',
      'QR-based attendance tracking for lab sessions with automated reports for instructors.',
      DATE_SUB(CURDATE(), INTERVAL 90 DAY), DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'COMPLETED', 'Mobile & Web', 1),
  (6, 'Research Paper Collaboration Hub',
      'A shared workspace for drafting and reviewing a joint research paper. Parked for now.',
      DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_ADD(CURDATE(), INTERVAL 60 DAY), 'ARCHIVED', 'Research', 1);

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
  (2, 4, 'FACULTY_ADVISOR'),
  -- Project 3 (completed): Tasin leads, Sarah helps, Prof. Miller advises
  (3, 1, 'TEAM_LEADER'),
  (3, 2, 'MEMBER'),
  (3, 4, 'FACULTY_ADVISOR'),
  -- Project 4 (ongoing): Tasin leads, full team + advisor
  (4, 1, 'TEAM_LEADER'),
  (4, 2, 'MEMBER'),
  (4, 3, 'MEMBER'),
  (4, 4, 'FACULTY_ADVISOR'),
  -- Project 5 (completed): Tasin leads, Omar helps, Prof. Miller advises
  (5, 1, 'TEAM_LEADER'),
  (5, 3, 'MEMBER'),
  (5, 4, 'FACULTY_ADVISOR'),
  -- Project 6 (on hold): Tasin leads, Sarah helps
  (6, 1, 'TEAM_LEADER'),
  (6, 2, 'MEMBER');

-- ----------------------------------------------------------------------------
-- Tasks — Project 1 (created by the leader, id 1)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (1, 'Requirement Analysis',       'Collect and document functional and non-functional requirements.', 2, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'COMPLETED',   'HIGH'),
  (1, 'Database Design',            'Design the ER model, tables, indexes and constraints for MySQL.',    3, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'COMPLETED',   'HIGH'),
  (1, 'Authentication Implementation', 'Register/login with JWT, BCrypt and role guards.',               3, 1, DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY),  'COMPLETED',   'MEDIUM'),
  (1, 'Backend API Development',    'REST APIs for projects, tasks and documents with validation.',      3, 1, DATE_SUB(CURDATE(), INTERVAL 9 DAY),  DATE_ADD(CURDATE(), INTERVAL 3 DAY),  'IN_PROGRESS', 'URGENT'),
  (1, 'Frontend Development',       'Vue 3 + Element Plus pages: dashboard, kanban board, documents.',    2, 1, DATE_SUB(CURDATE(), INTERVAL 7 DAY),  DATE_ADD(CURDATE(), INTERVAL 5 DAY),  'IN_PROGRESS', 'HIGH'),
  (1, 'Testing and Bug Fixing',     'Write and execute the test suites and fix reported issues.',         2, 1, DATE_SUB(CURDATE(), INTERVAL 8 DAY),  DATE_SUB(CURDATE(), INTERVAL 2 DAY),  'TODO',        'MEDIUM'),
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
-- Tasks — Project 3: Library Seat Booking System (COMPLETED)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (3, 'Requirements Gathering',    'Interview students and library staff about seat booking needs.', 2, 1, DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 52 DAY), 'COMPLETED', 'HIGH'),
  (3, 'Database Schema Design',    'Design seats, bookings and floor-plan tables.',                  3, 1, DATE_SUB(CURDATE(), INTERVAL 55 DAY), DATE_SUB(CURDATE(), INTERVAL 45 DAY), 'COMPLETED', 'HIGH'),
  (3, 'Seat Availability API',     'REST endpoints for seat map and reservation windows.',           3, 1, DATE_SUB(CURDATE(), INTERVAL 45 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'COMPLETED', 'MEDIUM'),
  (3, 'Booking UI',                'Live availability map with seat selection.',                     2, 1, DATE_SUB(CURDATE(), INTERVAL 30 DAY), DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'COMPLETED', 'MEDIUM'),
  (3, 'Final Testing & Handover',  'Full test pass, bug fixes and handover to the library team.',    3, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'COMPLETED', 'HIGH');

-- ----------------------------------------------------------------------------
-- Tasks — Project 4: AI-Powered Course FAQ Assistant (ACTIVE, ongoing)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (4, 'Collect FAQ Dataset',       'Gather course FAQs from past semesters and forums.',              2, 1, DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 7 DAY), 'COMPLETED',   'HIGH'),
  (4, 'Build Retrieval Pipeline',  'Chunk materials and wire up keyword + embedding search.',         3, 1, DATE_SUB(CURDATE(), INTERVAL 8 DAY),  DATE_ADD(CURDATE(), INTERVAL 2 DAY),  'IN_PROGRESS', 'URGENT'),
  (4, 'Design Chat UI',            'Clean chat interface with source citations.',                     2, 1, DATE_SUB(CURDATE(), INTERVAL 2 DAY),  DATE_ADD(CURDATE(), INTERVAL 6 DAY),  'TODO',        'MEDIUM'),
  (4, 'Fine-tune Answers',         'Improve answer quality with the advisor review loop.',            3, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY),  DATE_ADD(CURDATE(), INTERVAL 9 DAY),  'TODO',        'HIGH'),
  (4, 'Prepare Demo Script',       'Script the live Q&A demo for the defense.',                       NULL, 1, DATE_ADD(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 12 DAY), 'TODO',        'LOW'),
  (4, 'Write Documentation',       'User guide and setup README.',                                    2, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY),  DATE_SUB(CURDATE(), INTERVAL 1 DAY),  'IN_PROGRESS', 'MEDIUM');

-- ----------------------------------------------------------------------------
-- Tasks — Project 5: Smart Attendance Tracker (COMPLETED)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (5, 'Attendance Hardware Research', 'Evaluate QR scanners and NFC options for labs.',            3, 1, DATE_SUB(CURDATE(), INTERVAL 90 DAY), DATE_SUB(CURDATE(), INTERVAL 80 DAY), 'COMPLETED', 'MEDIUM'),
  (5, 'QR Check-in Flow',          'Generate per-session QR codes and validate check-ins.',          3, 1, DATE_SUB(CURDATE(), INTERVAL 78 DAY), DATE_SUB(CURDATE(), INTERVAL 55 DAY), 'COMPLETED', 'HIGH'),
  (5, 'Dashboard & Reports',       'Instructor dashboard with per-session attendance reports.',     1, 1, DATE_SUB(CURDATE(), INTERVAL 50 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'COMPLETED', 'MEDIUM'),
  (5, 'Deployment',                'Deploy the tracker for the lab pilot.',                          1, 1, DATE_SUB(CURDATE(), INTERVAL 28 DAY), DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'COMPLETED', 'HIGH');

-- ----------------------------------------------------------------------------
-- Tasks — Project 6: Research Paper Collaboration Hub (ARCHIVED = on hold)
-- ----------------------------------------------------------------------------
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority) VALUES
  (6, 'Literature Review',         'Survey related work on collaborative academic writing tools.',   2, 1, DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'COMPLETED', 'MEDIUM'),
  (6, 'Draft Writing',             'Write the introduction and methodology sections.',               1, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 10 DAY), 'TODO',      'MEDIUM'),
  (6, 'Peer Review Setup',         'Set up the shared annotation workflow with the advisor.',        2, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY),  DATE_ADD(CURDATE(), INTERVAL 15 DAY), 'TODO',      'LOW');

-- ----------------------------------------------------------------------------
-- Documents & feedback
-- Intentionally NOT seeded here: document rows reference physical files on
-- disk. During the demo, upload the example files from docs/samples/ through
-- the UI (Team Leader or Member), then post advisor feedback from the advisor
-- account. This also demonstrates the real upload/download/feedback workflow.
-- ----------------------------------------------------------------------------
