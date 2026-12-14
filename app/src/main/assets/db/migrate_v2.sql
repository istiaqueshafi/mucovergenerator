-- =====================================================================
--  Migration v1 -> v2 : group covers (Project Proposal)
--  A cover page can now name several students, so cover <-> student
--  becomes many-to-many. cover_history.student_id stays the first member;
--  the other members go into cover_member.
--  Fresh installs run schema.sql + seed.sql + this file;
--  upgrades from v1 run only this file (DatabaseHelper.onUpgrade).
-- =====================================================================
CREATE TABLE cover_member (
    cover_id   INTEGER NOT NULL,
    student_id TEXT    NOT NULL,
    PRIMARY KEY (cover_id, student_id),
    CONSTRAINT fk_cm_cover FOREIGN KEY (cover_id)
        REFERENCES cover_history (cover_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_cm_student FOREIGN KEY (student_id)
        REFERENCES student (student_id)     ON UPDATE CASCADE ON DELETE CASCADE
);
--#
CREATE INDEX idx_cm_student ON cover_member (student_id);
--#
DROP VIEW v_cover_details;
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
        IFNULL(c.course_title, '')      AS course_title,
        IFNULL((SELECT GROUP_CONCAT(ms.name, ', ')
                FROM   cover_member cm
                JOIN   student ms ON ms.student_id = cm.student_id
                WHERE  cm.cover_id = h.cover_id), '') AS members
FROM    cover_history h
JOIN    student s            ON s.student_id = h.student_id
JOIN    report_type rt       ON rt.type_id   = h.type_id
LEFT JOIN teacher t          ON t.teacher_id = h.teacher_id
LEFT JOIN course c           ON c.course_id  = h.course_id;
