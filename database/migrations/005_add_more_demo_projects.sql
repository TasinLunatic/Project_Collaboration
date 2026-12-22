-- ============================================================================
--  Migration 005 — add 4 more demo projects (run ONCE on the live database)
--  * Additive and name-based: never touches projects the user created
--    (e.g. "BCB official Website") and never touches users/profile/avatars.
--  * Cleans up a partially-applied previous attempt first.
--  * Fresh installs get the same data from sample_data.sql.
-- ============================================================================
USE project_kanban;

-- 1. Clean up the partially-applied earlier attempt (exact demo names only)
DELETE FROM projects
WHERE name IN ('Library Seat Booking System',
               'Smart Attendance Tracker',
               'Research Paper Collaboration Hub');

-- 2. Demo projects (auto ids; skip when a project with the same name exists)
INSERT INTO projects (name, description, start_date, deadline, status, category, created_by)
SELECT * FROM (SELECT
  'Library Seat Booking System',
  'A campus service that lets students reserve library seats in real time with a live availability map.',
  DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY),
  'COMPLETED', 'Campus Services', 1) t
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'Library Seat Booking System');

INSERT INTO projects (name, description, start_date, deadline, status, category, created_by)
SELECT * FROM (SELECT
  'AI-Powered Course FAQ Assistant',
  'A retrieval-based assistant that answers student questions from course materials and past Q&A.',
  DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_ADD(CURDATE(), INTERVAL 25 DAY),
  'ACTIVE', 'AI / Research', 1) t
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'AI-Powered Course FAQ Assistant');

INSERT INTO projects (name, description, start_date, deadline, status, category, created_by)
SELECT * FROM (SELECT
  'Smart Attendance Tracker',
  'QR-based attendance tracking for lab sessions with automated reports for instructors.',
  DATE_SUB(CURDATE(), INTERVAL 90 DAY), DATE_SUB(CURDATE(), INTERVAL 25 DAY),
  'COMPLETED', 'Mobile & Web', 1) t
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'Smart Attendance Tracker');

INSERT INTO projects (name, description, start_date, deadline, status, category, created_by)
SELECT * FROM (SELECT
  'Research Paper Collaboration Hub',
  'A shared workspace for drafting and reviewing a joint research paper. Parked for now.',
  DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_ADD(CURDATE(), INTERVAL 60 DAY),
  'ARCHIVED', 'Research', 1) t
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'Research Paper Collaboration Hub');

-- 3. Memberships (name + username based; duplicate-safe)
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'TEAM_LEADER' FROM projects p, users u
WHERE p.name = 'Library Seat Booking System' AND u.username = 'teamleader'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'MEMBER' FROM projects p, users u
WHERE p.name = 'Library Seat Booking System' AND u.username = 'sarah'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'FACULTY_ADVISOR' FROM projects p, users u
WHERE p.name = 'Library Seat Booking System' AND u.username = 'advisor'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);

INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'TEAM_LEADER' FROM projects p, users u
WHERE p.name = 'AI-Powered Course FAQ Assistant' AND u.username = 'teamleader'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'MEMBER' FROM projects p, users u
WHERE p.name = 'AI-Powered Course FAQ Assistant' AND u.username = 'sarah'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'MEMBER' FROM projects p, users u
WHERE p.name = 'AI-Powered Course FAQ Assistant' AND u.username = 'omar'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'FACULTY_ADVISOR' FROM projects p, users u
WHERE p.name = 'AI-Powered Course FAQ Assistant' AND u.username = 'advisor'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);

INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'TEAM_LEADER' FROM projects p, users u
WHERE p.name = 'Smart Attendance Tracker' AND u.username = 'teamleader'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'MEMBER' FROM projects p, users u
WHERE p.name = 'Smart Attendance Tracker' AND u.username = 'omar'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'FACULTY_ADVISOR' FROM projects p, users u
WHERE p.name = 'Smart Attendance Tracker' AND u.username = 'advisor'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);

INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'TEAM_LEADER' FROM projects p, users u
WHERE p.name = 'Research Paper Collaboration Hub' AND u.username = 'teamleader'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);
INSERT INTO project_members (project_id, user_id, role)
SELECT p.id, u.id, 'MEMBER' FROM projects p, users u
WHERE p.name = 'Research Paper Collaboration Hub' AND u.username = 'sarah'
  AND NOT EXISTS (SELECT 1 FROM project_members m WHERE m.project_id = p.id AND m.user_id = u.id);

-- 4. Tasks (name-based project, username-based assignee, CURDATE-relative dates)
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Requirements Gathering', 'Interview students and library staff about seat booking needs.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 52 DAY), 'COMPLETED', 'HIGH'
FROM projects p WHERE p.name = 'Library Seat Booking System';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Database Schema Design', 'Design seats, bookings and floor-plan tables.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_SUB(CURDATE(), INTERVAL 55 DAY), DATE_SUB(CURDATE(), INTERVAL 45 DAY), 'COMPLETED', 'HIGH'
FROM projects p WHERE p.name = 'Library Seat Booking System';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Seat Availability API', 'REST endpoints for seat map and reservation windows.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_SUB(CURDATE(), INTERVAL 45 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'COMPLETED', 'MEDIUM'
FROM projects p WHERE p.name = 'Library Seat Booking System';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Booking UI', 'Live availability map with seat selection.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 30 DAY), DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'COMPLETED', 'MEDIUM'
FROM projects p WHERE p.name = 'Library Seat Booking System';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Final Testing & Handover', 'Full test pass, bug fixes and handover to the library team.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'COMPLETED', 'HIGH'
FROM projects p WHERE p.name = 'Library Seat Booking System';

INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Collect FAQ Dataset', 'Gather course FAQs from past semesters and forums.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 7 DAY), 'COMPLETED', 'HIGH'
FROM projects p WHERE p.name = 'AI-Powered Course FAQ Assistant';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Build Retrieval Pipeline', 'Chunk materials and wire up keyword + embedding search.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_SUB(CURDATE(), INTERVAL 8 DAY), DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'IN_PROGRESS', 'URGENT'
FROM projects p WHERE p.name = 'AI-Powered Course FAQ Assistant';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Design Chat UI', 'Clean chat interface with source citations.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'TODO', 'MEDIUM'
FROM projects p WHERE p.name = 'AI-Powered Course FAQ Assistant';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Fine-tune Answers', 'Improve answer quality with the advisor review loop.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_ADD(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 9 DAY), 'TODO', 'HIGH'
FROM projects p WHERE p.name = 'AI-Powered Course FAQ Assistant';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Prepare Demo Script', 'Script the live Q&A demo for the defense.',
       NULL, 1,
       DATE_ADD(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 12 DAY), 'TODO', 'LOW'
FROM projects p WHERE p.name = 'AI-Powered Course FAQ Assistant';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Write Documentation', 'User guide and setup README.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'IN_PROGRESS', 'MEDIUM'
FROM projects p WHERE p.name = 'AI-Powered Course FAQ Assistant';

INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Attendance Hardware Research', 'Evaluate QR scanners and NFC options for labs.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_SUB(CURDATE(), INTERVAL 90 DAY), DATE_SUB(CURDATE(), INTERVAL 80 DAY), 'COMPLETED', 'MEDIUM'
FROM projects p WHERE p.name = 'Smart Attendance Tracker';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'QR Check-in Flow', 'Generate per-session QR codes and validate check-ins.',
       (SELECT id FROM users WHERE username = 'omar'), 1,
       DATE_SUB(CURDATE(), INTERVAL 78 DAY), DATE_SUB(CURDATE(), INTERVAL 55 DAY), 'COMPLETED', 'HIGH'
FROM projects p WHERE p.name = 'Smart Attendance Tracker';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Dashboard & Reports', 'Instructor dashboard with per-session attendance reports.',
       (SELECT id FROM users WHERE username = 'teamleader'), 1,
       DATE_SUB(CURDATE(), INTERVAL 50 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'COMPLETED', 'MEDIUM'
FROM projects p WHERE p.name = 'Smart Attendance Tracker';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Deployment', 'Deploy the tracker for the lab pilot.',
       (SELECT id FROM users WHERE username = 'teamleader'), 1,
       DATE_SUB(CURDATE(), INTERVAL 28 DAY), DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'COMPLETED', 'HIGH'
FROM projects p WHERE p.name = 'Smart Attendance Tracker';

INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Literature Review', 'Survey related work on collaborative academic writing tools.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'COMPLETED', 'MEDIUM'
FROM projects p WHERE p.name = 'Research Paper Collaboration Hub';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Draft Writing', 'Write the introduction and methodology sections.',
       (SELECT id FROM users WHERE username = 'teamleader'), 1,
       DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 10 DAY), 'TODO', 'MEDIUM'
FROM projects p WHERE p.name = 'Research Paper Collaboration Hub';
INSERT INTO tasks (project_id, title, description, assigned_to, created_by, start_date, due_date, status, priority)
SELECT p.id, 'Peer Review Setup', 'Set up the shared annotation workflow with the advisor.',
       (SELECT id FROM users WHERE username = 'sarah'), 1,
       DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 15 DAY), 'TODO', 'LOW'
FROM projects p WHERE p.name = 'Research Paper Collaboration Hub';
