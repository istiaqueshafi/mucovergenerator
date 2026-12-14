-- =====================================================================
--  MU Cover Generator : demo queries for the DBMS report
--  Run order (DB Browser for SQLite or the sqlite3 CLI):
--     1) schema.sql   2) seed.sql   3) migrate_v2.sql   4) this file
--  Every query below is also used (or mirrored) by the Android app.
-- =====================================================================
PRAGMA foreign_keys = ON;

-- ---------- DEMO DATA ------------------------------------------------
INSERT INTO student (student_id, name, batch) VALUES ('2301001', 'Shafi', '60');
INSERT INTO student (student_id, name, batch) VALUES ('2301002', 'Rahim', '60');

INSERT INTO cover_history (student_id, teacher_id, course_id, type_id, report_no, topic, output_format)
VALUES ('2301001',
        (SELECT teacher_id FROM teacher WHERE name = 'Rishad Amin Pulok'),
        (SELECT course_id  FROM course  WHERE course_code = 'CSE 232'),
        (SELECT type_id    FROM report_type WHERE type_name = 'Assignment'),
        '1', 'Sorting algorithms', 'PDF');

INSERT INTO cover_history (student_id, teacher_id, course_id, type_id, report_no, experiment_name, output_format)
VALUES ('2301001',
        (SELECT teacher_id FROM teacher WHERE name = 'Md.Tawsifur Rahman'),
        (SELECT course_id  FROM course  WHERE course_code = 'CSE 212'),
        (SELECT type_id    FROM report_type WHERE type_name = 'Lab Report'),
        '2', 'Half adder', 'PNG');

INSERT INTO cover_history (student_id, teacher_id, course_id, type_id, report_no, topic, output_format)
VALUES ('2301002',
        (SELECT teacher_id FROM teacher WHERE name = 'Rishad Amin Pulok'),
        (SELECT course_id  FROM course  WHERE course_code = 'CSE 232'),
        (SELECT type_id    FROM report_type WHERE type_name = 'Assignment'),
        '2', 'Graph traversal', 'PDF');

-- ---------- Q1  SELECT + WHERE + LIKE + ORDER BY (teacher search) ----
SELECT teacher_name, designation, course_code, course_title
FROM   v_teacher_details
WHERE  department = 'CSE'
  AND (teacher_name LIKE '%an%' OR course_code LIKE '%CSE 2%')
ORDER  BY teacher_name, course_code;

-- ---------- Q2  INNER JOIN : teacher + department + designation ------
SELECT t.name, g.title AS designation, d.dept_name
FROM   teacher t
JOIN   department  d ON d.dept_id  = t.dept_id
JOIN   designation g ON g.desig_id = t.desig_id
ORDER  BY d.dept_name, t.name;

-- ---------- Q3  LEFT JOIN : teachers that teach NO course ------------
SELECT t.name
FROM   teacher t
LEFT JOIN teacher_course tc ON tc.teacher_id = t.teacher_id
WHERE  tc.teacher_id IS NULL;

-- ---------- Q4  GROUP BY + HAVING : teachers with more than 1 course -
SELECT t.name, COUNT(*) AS courses
FROM   teacher t
JOIN   teacher_course tc ON tc.teacher_id = t.teacher_id
GROUP  BY t.teacher_id
HAVING COUNT(*) > 1;

-- ---------- Q5  Aggregate : teachers per department ------------------
SELECT d.dept_name, COUNT(t.teacher_id) AS teachers
FROM   department d
LEFT JOIN teacher t ON t.dept_id = d.dept_id
GROUP  BY d.dept_id
ORDER  BY teachers DESC;

-- ---------- Q6  View : full history with every name resolved ---------
SELECT cover_id, student_name, report_type, report_no, course_code, teacher_name, output_format
FROM   v_cover_details
ORDER  BY generated_at DESC;

-- ---------- Q7  Top teacher (ORDER BY ... LIMIT 1) -------------------
SELECT t.name, COUNT(*) AS covers
FROM   cover_history h
JOIN   teacher t ON t.teacher_id = h.teacher_id
GROUP  BY t.teacher_id
ORDER  BY covers DESC, t.name
LIMIT  1;

-- ---------- Q8  Covers per month (strftime) --------------------------
SELECT strftime('%Y-%m', generated_at) AS month, COUNT(*) AS covers
FROM   cover_history
GROUP  BY month
ORDER  BY month;

-- ---------- Q9  Subquery : students with more covers than average ----
SELECT student_id, COUNT(*) AS covers
FROM   cover_history
GROUP  BY student_id
HAVING COUNT(*) > (SELECT AVG(n) FROM (SELECT COUNT(*) AS n FROM cover_history GROUP BY student_id));

-- ---------- Q10 Correlated subquery : latest cover of each student ---
SELECT h.student_id, h.cover_id, h.generated_at
FROM   cover_history h
WHERE  h.cover_id = (SELECT MAX(h2.cover_id) FROM cover_history h2 WHERE h2.student_id = h.student_id);

-- ---------- Q11 UPDATE (fires trg_student_touch) ---------------------
UPDATE student SET batch = '61' WHERE student_id = '2301002';
SELECT student_id, batch, created_at, updated_at FROM student;

-- ---------- Q12 TRANSACTION : all-or-nothing -------------------------
BEGIN TRANSACTION;
    INSERT INTO student (student_id, name, batch) VALUES ('2301003', 'Karim', '60');
    INSERT INTO cover_history (student_id, type_id, report_no, output_format)
    VALUES ('2301003', 1, '1', 'PDF');
ROLLBACK;                      -- try COMMIT instead
SELECT COUNT(*) AS karim_rows FROM student WHERE student_id = '2301003';   -- 0 after ROLLBACK

-- ---------- Q13 DELETE (fires trg_cover_audit_delete) ----------------
DELETE FROM cover_history WHERE cover_id = 1;
SELECT cover_id, student_id, action, action_at FROM cover_history_audit ORDER BY audit_id;

-- ---------- Q14 Constraint demos (each statement must FAIL) ----------
-- Run them one by one; every one raises an error.
--   INSERT INTO cover_history (student_id, type_id, output_format) VALUES ('2301001', 1, 'DOC');   -- CHECK
--   INSERT INTO cover_history (student_id, type_id, output_format) VALUES ('9999999', 1, 'PDF');   -- FOREIGN KEY
--   INSERT INTO department (dept_name) VALUES ('cse');                                              -- UNIQUE (NOCASE)
--   DELETE FROM department WHERE dept_name = 'CSE';                                                 -- ON DELETE RESTRICT

-- ---------- Q15 Group cover (many-to-many: cover_history <-> student) -
-- A "Project Proposal" cover names several students. The first member is
-- cover_history.student_id, the others are rows in cover_member.
INSERT INTO report_type (type_name) VALUES ('Project Proposal');
INSERT INTO student (student_id, name, batch) VALUES ('242-115-225', 'Miftahul Islam Fahim', '61st');
INSERT INTO student (student_id, name, batch) VALUES ('242-115-212', 'Md. Obayedur Rahman',  '61st');
INSERT INTO cover_history (student_id, type_id, output_format)
VALUES ('242-115-225', (SELECT type_id FROM report_type WHERE type_name = 'Project Proposal'), 'PDF');
INSERT INTO cover_member (cover_id, student_id)
VALUES ((SELECT MAX(cover_id) FROM cover_history), '242-115-212');

-- all members of every group cover (GROUP_CONCAT aggregates the names)
SELECT cover_id, student_name AS first_member, members
FROM   v_cover_details
WHERE  report_type = 'Project Proposal';

-- how many covers has each student appeared on (as first member OR as member)?
SELECT s.name, COUNT(*) AS covers
FROM   student s
JOIN  (SELECT student_id FROM cover_history
       UNION ALL
       SELECT student_id FROM cover_member) x ON x.student_id = s.student_id
GROUP  BY s.student_id
ORDER  BY covers DESC;
