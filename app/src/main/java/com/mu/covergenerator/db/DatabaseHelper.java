package com.mu.covergenerator.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates and opens the local SQLite database (cover_generator.db).
 *
 * The schema and the seed data live in plain SQL files:
 *   app/src/main/assets/db/schema.sql   (tables, indexes, views, triggers)
 *   app/src/main/assets/db/seed.sql     (departments, designations, sample teachers)
 * so the very same files can be opened in DB Browser for SQLite for the DBMS report.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "cover_generator.db";
    public static final int DB_VERSION = 3;

    private static DatabaseHelper instance;
    private final Context appContext;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite ignores FOREIGN KEY constraints unless this is switched on for every connection
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        runScript(db, "db/schema.sql");
        runScript(db, "db/seed.sql");
        runScript(db, "db/migrate_v2.sql");   // v1 -> v2
        runScript(db, "db/migrate_v3.sql");   // v2 -> v3
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Migration steps run only for databases that are older than each version,
        // so existing history and teacher data are strictly preserved.
        if (oldVersion < 2) {
            runScript(db, "db/migrate_v2.sql");   // cover_member table (group covers)
        }
        if (oldVersion < 3) {
            runScript(db, "db/migrate_v3.sql");   // version 3 schema verification
        }
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Non-destructive: preserve all existing user data, tables, and records.
    }

    // ------------------------------------------------------------------
    //  SQL script loader
    // ------------------------------------------------------------------

    private void runScript(SQLiteDatabase db, String assetPath) {
        try (InputStream in = appContext.getAssets().open(assetPath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {

            StringBuilder script = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                script.append(line).append('\n');
            }
            for (String statement : splitStatements(script.toString())) {
                db.execSQL(statement);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read SQL script: " + assetPath, e);
        }
    }

    /**
     * Statements are separated by a line that contains only "--#".
     * (A plain split on ';' would break CREATE TRIGGER ... BEGIN ... END.)
     * Ordinary "-- comment" lines are dropped.
     */
    static List<String> splitStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String line : script.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.equals("--#")) {
                addIfNotBlank(statements, current);
                current.setLength(0);
            } else if (!trimmed.startsWith("--")) {
                current.append(line).append('\n');
            }
        }
        addIfNotBlank(statements, current);
        return statements;
    }

    private static void addIfNotBlank(List<String> list, StringBuilder sb) {
        String s = sb.toString().trim();
        if (!s.isEmpty()) {
            list.add(s);
        }
    }
}
