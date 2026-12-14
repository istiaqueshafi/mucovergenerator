package com.mu.covergenerator.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/**
 * "Find the row, or insert it" helpers shared by the DAOs.
 * Always call them inside a transaction.
 */
final class DbLookup {

    private DbLookup() {}

    /** trim + collapse repeated spaces; null becomes "". */
    static String clean(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ");
    }

    /** "Department of CSE" -> "CSE" (the cover page stores it with that prefix). */
    static String normalizeDepartment(String dept) {
        String d = clean(dept);
        if (d.toLowerCase().startsWith("department of ")) {
            d = d.substring("department of ".length()).trim();
        }
        return d;
    }

    /** Escapes % _ \ so user text is matched literally inside LIKE ... ESCAPE '\'. */
    static String likePattern(String text) {
        String t = clean(text)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + t + "%";
    }

    static long queryId(SQLiteDatabase db, String sql, String... args) {
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst() ? c.getLong(0) : -1;
        }
    }

    static long getOrCreateDepartment(SQLiteDatabase db, String name) {
        String n = normalizeDepartment(name);
        if (n.isEmpty()) n = "Other";
        long id = queryId(db, "SELECT dept_id FROM department WHERE dept_name = ? COLLATE NOCASE", n);
        if (id != -1) return id;
        ContentValues cv = new ContentValues();
        cv.put("dept_name", n);
        return db.insertOrThrow("department", null, cv);
    }

    /** returns -1 when no designation was given */
    static long getOrCreateDesignation(SQLiteDatabase db, String title) {
        String t = clean(title);
        if (t.isEmpty()) return -1;
        long id = queryId(db, "SELECT desig_id FROM designation WHERE title = ? COLLATE NOCASE", t);
        if (id != -1) return id;
        ContentValues cv = new ContentValues();
        cv.put("title", t);
        return db.insertOrThrow("designation", null, cv);
    }

    /** A course is identified by its code; a course without a code is identified by its title. */
    static long getOrCreateCourse(SQLiteDatabase db, String code, String title) {
        String cd = clean(code);
        String tt = clean(title);
        if (cd.isEmpty() && tt.isEmpty()) return -1;

        if (!cd.isEmpty()) {
            long id = queryId(db, "SELECT course_id FROM course WHERE course_code = ? COLLATE NOCASE", cd);
            if (id != -1) {
                if (!tt.isEmpty()) {
                    // fill in a missing title, never overwrite an existing one
                    db.execSQL("UPDATE course SET course_title = ? WHERE course_id = ? AND course_title = ''",
                            new Object[]{tt, id});
                }
                return id;
            }
        } else {
            long id = queryId(db,
                    "SELECT course_id FROM course WHERE course_code = '' AND course_title = ? COLLATE NOCASE", tt);
            if (id != -1) return id;
        }
        ContentValues cv = new ContentValues();
        cv.put("course_code", cd);
        cv.put("course_title", tt);
        return db.insertOrThrow("course", null, cv);
    }

    static long getOrCreateReportType(SQLiteDatabase db, String name) {
        String n = clean(name);
        if (n.isEmpty()) n = "Assignment";
        long id = queryId(db, "SELECT type_id FROM report_type WHERE type_name = ? COLLATE NOCASE", n);
        if (id != -1) return id;
        ContentValues cv = new ContentValues();
        cv.put("type_name", n);
        return db.insertOrThrow("report_type", null, cv);
    }

    /**
     * Finds (name, department) or inserts it with the given source.
     * An existing 'manual' teacher is upgraded when a trusted source ('seed'/'cloud') brings it.
     */
    static long getOrCreateTeacher(SQLiteDatabase db, String name, String designation,
                                   String department, String source) {
        String n = clean(name);
        if (n.isEmpty()) return -1;

        long deptId = getOrCreateDepartment(db, department);
        long desigId = getOrCreateDesignation(db, designation);

        long teacherId = queryId(db,
                "SELECT teacher_id FROM teacher WHERE name = ? COLLATE NOCASE AND dept_id = ?",
                n, String.valueOf(deptId));

        if (teacherId == -1) {
            ContentValues cv = new ContentValues();
            cv.put("name", n);
            if (desigId != -1) cv.put("desig_id", desigId);
            cv.put("dept_id", deptId);
            cv.put("source", source);
            return db.insertOrThrow("teacher", null, cv);
        }

        // text typed on a cover page must never overwrite a trusted teacher record
        if (TeacherDao.SOURCE_MANUAL.equals(source)) return teacherId;

        ContentValues upd = new ContentValues();
        if (desigId != -1) upd.put("desig_id", desigId);
        upd.put("source", source);
        if (upd.size() > 0) {
            db.update("teacher", upd, "teacher_id = ?", new String[]{String.valueOf(teacherId)});
        }
        return teacherId;
    }
}
