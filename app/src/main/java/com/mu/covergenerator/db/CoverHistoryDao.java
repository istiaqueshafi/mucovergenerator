package com.mu.covergenerator.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/** SQL access for generated cover pages (history + statistics). */
public class CoverHistoryDao {

    public static final String FORMAT_PDF = "PDF";
    public static final String FORMAT_PNG = "PNG";
    public static final String FORMAT_SHARE = "SHARE";

    /** Values typed on the cover page when the user exports it. */
    public static class NewCover {
        public String studentId, studentName, batch;
        public String reportType, reportNo, topic, experimentName, submissionDate;
        public String teacherName, teacherDesignation, teacherDepartment;
        public String courseCode, courseTitle;
        public String outputFormat;
        /** other group members as {name, studentId}; the first member is studentId/studentName */
        public List<String[]> extraMembers = new ArrayList<>();
    }

    /** One row of v_cover_details. */
    public static class CoverRecord {
        public long coverId;
        public String generatedAt, outputFormat, reportType, reportNo, topic, experimentName, submissionDate;
        public String studentId, studentName, batch;
        public String teacherName, courseCode, courseTitle;
        public String members = "";   // other group members, comma separated
    }

    /** Aggregate numbers for the summary card. */
    public static class Stats {
        public int total, thisMonth, pdf, png, share;
        public String topTeacher = "";
        public int topTeacherCount;
        public String topCourse = "";
        public int topCourseCount;
        public List<String> perDepartment = new ArrayList<>();
    }

    private final DatabaseHelper helper;

    public CoverHistoryDao(Context context) {
        this.helper = DatabaseHelper.getInstance(context);
    }

    /**
     * Saves one generated cover. Everything happens in ONE transaction:
     * student (insert or update) -> teacher -> course -> report type -> cover_history row.
     * If any step fails, nothing is stored.
     *
     * @return the new cover_id, or -1 when the student name / ID is missing
     */
    public long insertCover(NewCover in) {
        String studentId = DbLookup.clean(in.studentId);
        String studentName = DbLookup.clean(in.studentName);
        if (studentId.isEmpty() || studentName.isEmpty()) return -1;

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            // 1. student: INSERT OR IGNORE + UPDATE
            //    (the shorter "UPSERT" syntax needs SQLite 3.24 = Android 11, but minSdk is 23)
            db.execSQL("INSERT OR IGNORE INTO student (student_id, name, batch) VALUES (?, ?, ?)",
                    new Object[]{studentId, studentName, DbLookup.clean(in.batch)});
            db.execSQL("UPDATE student SET name = ?, batch = ? WHERE student_id = ?",
                    new Object[]{studentName, DbLookup.clean(in.batch), studentId});

            // 2. teacher (typed text -> 'manual' source, so it never pollutes the search list)
            long teacherId = resolveTeacher(db, in);

            // 3. course
            long courseId = DbLookup.getOrCreateCourse(db, in.courseCode, in.courseTitle);

            // 4. report type
            long typeId = DbLookup.getOrCreateReportType(db, in.reportType);

            // 5. history row
            ContentValues cv = new ContentValues();
            cv.put("student_id", studentId);
            if (teacherId != -1) cv.put("teacher_id", teacherId);
            if (courseId != -1) cv.put("course_id", courseId);
            cv.put("type_id", typeId);
            cv.put("report_no", DbLookup.clean(in.reportNo));
            cv.put("topic", DbLookup.clean(in.topic));
            cv.put("experiment_name", DbLookup.clean(in.experimentName));
            cv.put("submission_date", DbLookup.clean(in.submissionDate));
            cv.put("output_format", in.outputFormat);
            long coverId = db.insertOrThrow("cover_history", null, cv);

            // 6. other group members (many-to-many: cover_member)
            for (String[] m : in.extraMembers) {
                String memberName = DbLookup.clean(m[0]);
                String memberId = DbLookup.clean(m[1]);
                if (memberName.isEmpty() || memberId.isEmpty() || memberId.equals(studentId)) continue;

                db.execSQL("INSERT OR IGNORE INTO student (student_id, name, batch) VALUES (?, ?, ?)",
                        new Object[]{memberId, memberName, DbLookup.clean(in.batch)});
                db.execSQL("INSERT OR IGNORE INTO cover_member (cover_id, student_id) VALUES (?, ?)",
                        new Object[]{coverId, memberId});
            }

            db.setTransactionSuccessful();
            return coverId;
        } finally {
            db.endTransaction();
        }
    }

    private long resolveTeacher(SQLiteDatabase db, NewCover in) {
        String name = DbLookup.clean(in.teacherName);
        if (name.isEmpty()) return -1;

        String dept = DbLookup.normalizeDepartment(in.teacherDepartment);
        if (dept.isEmpty()) {
            // no department typed: reuse an existing teacher with that name if there is one
            long existing = DbLookup.queryId(db,
                    "SELECT teacher_id FROM teacher WHERE name = ? COLLATE NOCASE LIMIT 1", name);
            if (existing != -1) return existing;
        }
        return DbLookup.getOrCreateTeacher(db, name, in.teacherDesignation, dept, TeacherDao.SOURCE_MANUAL);
    }

    /** History list from the view, newest first. Empty filter = everything. */
    public List<CoverRecord> getHistory(String filter) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String like = DbLookup.likePattern(filter);

        String sql = "SELECT cover_id, generated_at, output_format, report_type, report_no, topic, "
                + "experiment_name, submission_date, student_id, student_name, batch, "
                + "teacher_name, course_code, course_title, members "
                + "FROM v_cover_details "
                + "WHERE (student_name LIKE ? ESCAPE '\\' OR student_id LIKE ? ESCAPE '\\' "
                + "    OR teacher_name LIKE ? ESCAPE '\\' OR course_code LIKE ? ESCAPE '\\' "
                + "    OR course_title LIKE ? ESCAPE '\\') "
                + "ORDER BY generated_at DESC, cover_id DESC";

        List<CoverRecord> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, new String[]{like, like, like, like, like})) {
            while (c.moveToNext()) {
                CoverRecord r = new CoverRecord();
                r.coverId = c.getLong(0);
                r.generatedAt = c.getString(1);
                r.outputFormat = c.getString(2);
                r.reportType = c.getString(3);
                r.reportNo = c.getString(4);
                r.topic = c.getString(5);
                r.experimentName = c.getString(6);
                r.submissionDate = c.getString(7);
                r.studentId = c.getString(8);
                r.studentName = c.getString(9);
                r.batch = c.getString(10);
                r.teacherName = c.getString(11);
                r.courseCode = c.getString(12);
                r.courseTitle = c.getString(13);
                r.members = c.getString(14);
                list.add(r);
            }
        }
        return list;
    }

    /** DELETE one history row (the audit trigger records it). */
    public boolean delete(long coverId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete("cover_history", "cover_id = ?", new String[]{String.valueOf(coverId)}) > 0;
    }

    /** Aggregate queries: COUNT, GROUP BY, JOIN, ORDER BY ... LIMIT 1. */
    public Stats getStats() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Stats s = new Stats();

        s.total = scalarInt(db, "SELECT COUNT(*) FROM cover_history");
        s.thisMonth = scalarInt(db,
                "SELECT COUNT(*) FROM cover_history "
                        + "WHERE strftime('%Y-%m', generated_at) = strftime('%Y-%m', 'now', 'localtime')");

        try (Cursor c = db.rawQuery(
                "SELECT output_format, COUNT(*) FROM cover_history GROUP BY output_format", null)) {
            while (c.moveToNext()) {
                String f = c.getString(0);
                int n = c.getInt(1);
                if (FORMAT_PDF.equals(f)) s.pdf = n;
                else if (FORMAT_PNG.equals(f)) s.png = n;
                else if (FORMAT_SHARE.equals(f)) s.share = n;
            }
        }

        try (Cursor c = db.rawQuery(
                "SELECT t.name, COUNT(*) AS n "
                        + "FROM cover_history h JOIN teacher t ON t.teacher_id = h.teacher_id "
                        + "GROUP BY t.teacher_id ORDER BY n DESC, t.name LIMIT 1", null)) {
            if (c.moveToFirst()) {
                s.topTeacher = c.getString(0);
                s.topTeacherCount = c.getInt(1);
            }
        }

        try (Cursor c = db.rawQuery(
                "SELECT (CASE WHEN c.course_code <> '' THEN c.course_code ELSE c.course_title END) AS label, "
                        + "COUNT(*) AS n "
                        + "FROM cover_history h JOIN course c ON c.course_id = h.course_id "
                        + "GROUP BY c.course_id ORDER BY n DESC, label LIMIT 1", null)) {
            if (c.moveToFirst()) {
                s.topCourse = c.getString(0);
                s.topCourseCount = c.getInt(1);
            }
        }

        try (Cursor c = db.rawQuery(
                "SELECT d.dept_name, COUNT(*) AS n "
                        + "FROM cover_history h "
                        + "JOIN teacher t    ON t.teacher_id = h.teacher_id "
                        + "JOIN department d ON d.dept_id = t.dept_id "
                        + "GROUP BY d.dept_id ORDER BY n DESC, d.dept_name", null)) {
            while (c.moveToNext()) {
                s.perDepartment.add(c.getString(0) + ": " + c.getInt(1));
            }
        }
        return s;
    }

    private int scalarInt(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}
