-- =====================================================================
--  MU Cover Generator : relational schema (SQLite, 3NF)
--  Statements are separated by a line that contains only "--#"
--  (the app's DatabaseHelper splits on that marker, because triggers
--   contain ';' inside BEGIN ... END).
--  Foreign keys must be ON:  PRAGMA foreign_keys = ON;   (the app does
--  this in DatabaseHelper.onConfigure)
-- =====================================================================

-- ---------- 1. DEPARTMENT -------------------------------------------
CREATE TABLE department (
    dept_id    INTEGER PRIMARY KEY AUTOINCREMENT,
    dept_name  TEXT NOT NULL COLLATE NOCASE UNIQUE,
    CONSTRAINT ck_dept_name CHECK (length(trim(dept_name)) > 0)
);
--#
-- ---------- 2. DESIGNATION ------------------------------------------
CREATE TABLE designation (
    desig_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    title      TEXT NOT NULL COLLATE NOCASE UNIQUE,
    CONSTRAINT ck_desig_title CHECK (length(trim(title)) > 0)
);
--#
-- ---------- 3. TEACHER ----------------------------------------------
--  source: 'seed'   = built-in sample data
--          'cloud'  = synced from Firebase Firestore (admin-approved)
--          'manual' = typed by a student on a cover page (not searchable)
CREATE TABLE teacher (
    teacher_id INTEGER PRIMARY KEY AUTOINCREMENT,
    name       TEXT NOT NULL COLLATE NOCASE,
    desig_id   INTEGER,
    dept_id    INTEGER NOT NULL,
    source     TEXT NOT NULL DEFAULT 'cloud',
    created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
    CONSTRAINT ck_teacher_name   CHECK (length(trim(name)) > 0),
    CONSTRAINT ck_teacher_source CHECK (source IN ('seed','cloud','manual')),
    CONSTRAINT uq_teacher UNIQUE (name, dept_id),
    CONSTRAINT fk_teacher_desig FOREIGN KEY (desig_id)
        REFERENCES designation (desig_id) ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_teacher_dept FOREIGN KEY (dept_id)
        REFERENCES department (dept_id)   ON UPDATE CASCADE ON DELETE RESTRICT
);
--#
-- ---------- 4. COURSE ------------------------------------------------
CREATE TABLE course (
    course_id    INTEGER PRIMARY KEY AUTOINCREMENT,
    course_code  TEXT NOT NULL DEFAULT '' COLLATE NOCASE,
    course_title TEXT NOT NULL DEFAULT '' COLLATE NOCASE,
    CONSTRAINT ck_course CHECK (length(trim(course_code)) > 0 OR length(trim(course_title)) > 0)
);
--#
-- a course is identified by its code; if it has no code, by its title
CREATE UNIQUE INDEX uq_course_code ON course (course_code) WHERE course_code <> '';
--#
CREATE UNIQUE INDEX uq_course_title_nocode ON course (course_title) WHERE course_code = '';
--#
-- ---------- 5. TEACHER_COURSE  (many-to-many) ------------------------
CREATE TABLE teacher_course (
    teacher_id INTEGER NOT NULL,
    course_id  INTEGER NOT NULL,
    PRIMARY KEY (teacher_id, course_id),
    CONSTRAINT fk_tc_teacher FOREIGN KEY (teacher_id)
        REFERENCES teacher (teacher_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_tc_course FOREIGN KEY (course_id)
        REFERENCES course (course_id)   ON UPDATE CASCADE ON DELETE CASCADE
);
--#
-- ---------- 6. STUDENT ----------------------------------------------
CREATE TABLE student (
    student_id TEXT PRIMARY KEY,                 -- university ID
    name       TEXT NOT NULL,
    batch      TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now','localtime')),
    CONSTRAINT ck_student_id   CHECK (length(trim(student_id)) > 0),
    CONSTRAINT ck_student_name CHECK (length(trim(name)) > 0)
);
--#
-- ---------- 7. REPORT_TYPE ------------------------------------------
CREATE TABLE report_type (
    type_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    type_name TEXT NOT NULL COLLATE NOCASE UNIQUE,
    CONSTRAINT ck_type_name CHECK (length(trim(type_name)) > 0)
);
--#
-- ---------- 8. COVER_HISTORY  (one row per generated cover page) -----
CREATE TABLE cover_history (
    cover_id        INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id      TEXT    NOT NULL,
    teacher_id      INTEGER,
    course_id       INTEGER,
    type_id         INTEGER NOT NULL,
    report_no       TEXT    NOT NULL DEFAULT '',
    topic           TEXT    NOT NULL DEFAULT '',
    experiment_name TEXT    NOT NULL DEFAULT '',
    submission_date TEXT    NOT NULL DEFAULT '',
    output_format   TEXT    NOT NULL,
    generated_at    TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
    CONSTRAINT ck_output_format CHECK (output_format IN ('PDF','PNG','SHARE')),
    CONSTRAINT fk_cover_student FOREIGN KEY (student_id)
        REFERENCES student (student_id)  ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_cover_teacher FOREIGN KEY (teacher_id)
        REFERENCES teacher (teacher_id)  ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_cover_course FOREIGN KEY (course_id)
        REFERENCES course (course_id)    ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_cover_type FOREIGN KEY (type_id)
        REFERENCES report_type (type_id) ON UPDATE CASCADE ON DELETE RESTRICT
);
--#
-- ---------- 9. AUDIT TABLE (filled by a trigger) ---------------------
CREATE TABLE cover_history_audit (
    audit_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    cover_id   INTEGER NOT NULL,
    student_id TEXT    NOT NULL,
    action     TEXT    NOT NULL,
    action_at  TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
--#
-- ---------- INDEXES ---------------------------------------------------
CREATE INDEX idx_teacher_name       ON teacher (name);
--#
CREATE INDEX idx_teacher_dept       ON teacher (dept_id);
--#
CREATE INDEX idx_tc_course          ON teacher_course (course_id);
--#
CREATE INDEX idx_cover_student      ON cover_history (student_id);
--#
CREATE INDEX idx_cover_teacher      ON cover_history (teacher_id);
--#
CREATE INDEX idx_cover_generated_at ON cover_history (generated_at);
--#
-- ---------- VIEWS -----------------------------------------------------
-- searchable teacher list (hides 'manual' teachers); LEFT JOINs keep
-- teachers that have no designation / no course yet
CREATE VIEW v_teacher_details AS
SELECT  t.teacher_id,
        t.name                          AS teacher_name,
        IFNULL(g.title, '')             AS designation,
        d.dept_name                     AS department,
        IFNULL(c.course_title, '')      AS course_title,
        IFNULL(c.course_code, '')       AS course_code
FROM    teacher t
JOIN    department d          ON d.dept_id    = t.dept_id
LEFT JOIN designation g       ON g.desig_id   = t.desig_id
LEFT JOIN teacher_course tc   ON tc.teacher_id = t.teacher_id
LEFT JOIN course c            ON c.course_id  = tc.course_id
WHERE   t.source <> 'manual';
--#
CREATE VIEW v_cover_details AS
SELECT  h.cover_id,
        h.generated_at,
        h.output_format,
        rt.type_name                    AS report_type,
        h.report_no,
        h.topic,
        h.experiment_name,
        h.submission_date,
        s.student_id,
        s.name                          AS student_name,
        s.batch,
        IFNULL(t.name, '')              AS teacher_name,
        IFNULL(c.course_code, '')       AS course_code,
        IFNULL(c.course_title, '')      AS course_title
FROM    cover_history h
JOIN    student s            ON s.student_id = h.student_id
JOIN    report_type rt       ON rt.type_id   = h.type_id
LEFT JOIN teacher t          ON t.teacher_id = h.teacher_id
LEFT JOIN course c           ON c.course_id  = h.course_id;
--#
-- ---------- TRIGGERS --------------------------------------------------
-- keep student.updated_at fresh
CREATE TRIGGER trg_student_touch
AFTER UPDATE ON student
FOR EACH ROW
BEGIN
    UPDATE student SET updated_at = datetime('now','localtime')
    WHERE student_id = NEW.student_id;
END;
--#
-- audit every generated cover
CREATE TRIGGER trg_cover_audit_insert
AFTER INSERT ON cover_history
FOR EACH ROW
BEGIN
    INSERT INTO cover_history_audit (cover_id, student_id, action)
    VALUES (NEW.cover_id, NEW.student_id, 'INSERT');
END;
--#
-- audit every deleted cover
CREATE TRIGGER trg_cover_audit_delete
AFTER DELETE ON cover_history
FOR EACH ROW
BEGIN
    INSERT INTO cover_history_audit (cover_id, student_id, action)
    VALUES (OLD.cover_id, OLD.student_id, 'DELETE');
END;
