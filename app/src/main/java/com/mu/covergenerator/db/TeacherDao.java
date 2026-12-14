package com.mu.covergenerator.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.mu.covergenerator.Teacher;

import java.util.ArrayList;
import java.util.List;

/** SQL access for teachers, their departments and the courses they teach. */
public class TeacherDao {

    public static final String SOURCE_SEED = "seed";
    public static final String SOURCE_CLOUD = "cloud";
    public static final String SOURCE_MANUAL = "manual";

    private static final String ALL_DEPARTMENTS = "All Departments";

    private final DatabaseHelper helper;

    public TeacherDao(Context context) {
        this.helper = DatabaseHelper.getInstance(context);
    }

    /**
     * SELECT ... FROM v_teacher_details WHERE ... LIKE ... ORDER BY ...
     * (replaces the old in-memory filter loop)
     */
    public List<Teacher> search(String department, String query) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String like = DbLookup.likePattern(query);
        String dept = DbLookup.normalizeDepartment(department);
        boolean allDepts = dept.isEmpty() || dept.equalsIgnoreCase(ALL_DEPARTMENTS);

        String sql = "SELECT teacher_name, designation, department, course_title, course_code "
                + "FROM v_teacher_details "
                + "WHERE (teacher_name LIKE ? ESCAPE '\\' "
                + "    OR course_code  LIKE ? ESCAPE '\\' "
                + "    OR course_title LIKE ? ESCAPE '\\') "
                + (allDepts ? "" : "AND department = ? COLLATE NOCASE ")
                + "ORDER BY teacher_name, course_code";

        String[] args = allDepts
                ? new String[]{like, like, like}
                : new String[]{like, like, like, dept};

        List<Teacher> result = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                result.add(new Teacher(
                        c.getString(0),   // name
                        c.getString(1),   // designation
                        c.getString(2),   // department
                        c.getString(3),   // course title
                        c.getString(4))); // course code
            }
        }
        return result;
    }

    /** true if this teacher is already linked to this course code (offline duplicate check). */
    public boolean isAssigned(String teacherName, String courseCode) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT 1 FROM v_teacher_details "
                + "WHERE teacher_name = ? COLLATE NOCASE AND course_code = ? COLLATE NOCASE LIMIT 1";
        try (Cursor c = db.rawQuery(sql,
                new String[]{DbLookup.clean(teacherName), DbLookup.clean(courseCode)})) {
            return c.moveToFirst();
        }
    }

    /**
     * Copies the teachers that came from Firebase into SQLite.
     * One transaction for the whole batch; running it again never creates duplicates
     * (UNIQUE (name, dept_id) + the "find or insert" helpers).
     */
    public void syncFromCloud(List<Teacher> teachers) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (Teacher t : teachers) {
                long teacherId = DbLookup.getOrCreateTeacher(db,
                        t.getName(), t.getDesignation(), t.getDepartment(), SOURCE_CLOUD);
                if (teacherId == -1) continue;

                long courseId = DbLookup.getOrCreateCourse(db,
                        t.getDefaultCourseCode(), t.getDefaultCourseTitle());
                if (courseId != -1) {
                    db.execSQL("INSERT OR IGNORE INTO teacher_course (teacher_id, course_id) VALUES (?, ?)",
                            new Object[]{teacherId, courseId});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** number of rows in the searchable list (used in the history/statistics screen). */
    public int countSearchableTeachers() {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(DISTINCT teacher_id) FROM v_teacher_details", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}
