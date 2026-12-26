package com.prepai.database;

import com.prepai.exception.DatabaseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DatabaseMigrationTest {

    @Test
    public void testMigrateV1ToV2(@TempDir Path tempDir) throws Exception {
        String dbPath = tempDir.resolve("migration_test.db").toString();

        String schemaV1 = loadSchemaV1();

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
                Statement stmt = conn.createStatement()) {
            for (String statement : schemaV1.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
            stmt.execute("PRAGMA user_version = 1;");

            stmt.execute("INSERT INTO users (id, full_name, email, password_hash, created_at) "
                    + "VALUES (1, 'Student Test', 'student@test.com', 'dummy_hash', '2026-11-09T00:00:00Z');");
            stmt.execute("INSERT INTO categories (id, name, sort_order) VALUES (1, 'Java Programming', 1);");
            stmt.execute(
                    "INSERT INTO questions (id, category_id, difficulty, question_text, option_a, option_b, option_c, option_d, correct_option, explanation) "
                            + "VALUES (1, 1, 'EASY', 'What is JVM?', 'Java Virtual Machine', 'Java Vector Machine', 'Joint Virtual Mode', 'None', 'A', 'JVM executes bytecode.');");
            stmt.execute(
                    "INSERT INTO quiz_attempts (id, user_id, difficulty, question_count, time_limit_seconds, time_taken_seconds, correct_count, wrong_count, unanswered_count, score_percent, auto_submitted, submitted_at) "
                            + "VALUES (1, 1, 'EASY', 1, 75, 45, 1, 0, 0, 100.0, 0, '2026-11-09T00:05:00Z');");
            stmt.execute(
                    "INSERT INTO attempt_answers (id, attempt_id, question_id, position, selected_option, is_correct) "
                            + "VALUES (1, 1, 1, 1, 'A', 1);");
        }

        DatabaseManager dbManager = new DatabaseManager(dbPath);
        assertEquals(1, dbManager.getUserVersion());

        dbManager.initialize();

        assertEquals(3, dbManager.getUserVersion());

        try (Connection conn = dbManager.getConnection();
                Statement stmt = conn.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SELECT full_name, email FROM users WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals("Student Test", rs.getString("full_name"));
                assertEquals("student@test.com", rs.getString("email"));
            }

            try (ResultSet rs = stmt
                    .executeQuery("SELECT source, topic, skill_type, question_text FROM questions WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals("BANK", rs.getString("source"));
                assertEquals("JVM & Memory Management", rs.getString("topic"));
                assertEquals("CONCEPTUAL", rs.getString("skill_type"));
                assertEquals("What is JVM?", rs.getString("question_text"));
            }

            try (ResultSet rs = stmt
                    .executeQuery("SELECT topic, ai_advice, score_percent FROM quiz_attempts WHERE id = 1")) {
                assertTrue(rs.next());
                assertNull(rs.getString("topic"));
                assertNull(rs.getString("ai_advice"));
                assertEquals(100.0, rs.getDouble("score_percent"), 0.001);
            }

            try (ResultSet rs = stmt.executeQuery("SELECT position, is_correct FROM attempt_answers WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt("position"));
                assertEquals(1, rs.getInt("is_correct"));
            }
        }

        dbManager.initialize();
        assertEquals(3, dbManager.getUserVersion());

        try (Connection conn = dbManager.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM questions")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    public void testMigrateV2ToV3(@TempDir Path tempDir) throws Exception {
        String dbPath = tempDir.resolve("migration_v2_test.db").toString();

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
                Statement stmt = conn.createStatement()) {
            stmt.execute(
                    "CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, full_name TEXT NOT NULL, email TEXT NOT NULL UNIQUE COLLATE NOCASE, password_hash TEXT NOT NULL, created_at TEXT NOT NULL);");
            stmt.execute(
                    "CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, sort_order INTEGER NOT NULL);");
            stmt.execute(
                    "CREATE TABLE questions (id INTEGER PRIMARY KEY AUTOINCREMENT, category_id INTEGER NOT NULL REFERENCES categories(id) ON DELETE CASCADE, difficulty TEXT NOT NULL, question_text TEXT NOT NULL, option_a TEXT NOT NULL, option_b TEXT NOT NULL, option_c TEXT NOT NULL, option_d TEXT NOT NULL, correct_option TEXT NOT NULL, explanation TEXT NOT NULL, source TEXT NOT NULL DEFAULT 'BANK');");
            stmt.execute(
                    "CREATE TABLE quiz_attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, difficulty TEXT NOT NULL, question_count INTEGER NOT NULL, time_limit_seconds INTEGER NOT NULL, time_taken_seconds INTEGER NOT NULL, correct_count INTEGER NOT NULL, wrong_count INTEGER NOT NULL, unanswered_count INTEGER NOT NULL, score_percent REAL NOT NULL, auto_submitted INTEGER NOT NULL, submitted_at TEXT NOT NULL, topic TEXT NULL);");
            stmt.execute(
                    "CREATE TABLE quiz_attempt_categories (attempt_id INTEGER NOT NULL REFERENCES quiz_attempts(id) ON DELETE CASCADE, category_id INTEGER NOT NULL REFERENCES categories(id) ON DELETE CASCADE, PRIMARY KEY (attempt_id, category_id));");
            stmt.execute(
                    "CREATE TABLE attempt_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, attempt_id INTEGER NOT NULL REFERENCES quiz_attempts(id) ON DELETE CASCADE, question_id INTEGER NOT NULL REFERENCES questions(id) ON DELETE CASCADE, position INTEGER NOT NULL, selected_option TEXT, is_correct INTEGER NOT NULL, UNIQUE (attempt_id, position));");
            stmt.execute(
                    "CREATE TABLE user_preferences (user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE, theme TEXT NOT NULL);");
            stmt.execute("PRAGMA user_version = 2;");

            stmt.execute("INSERT INTO categories (id, name, sort_order) VALUES (8, 'Aptitude', 8);");
            stmt.execute(
                    "INSERT INTO questions (id, category_id, difficulty, question_text, option_a, option_b, option_c, option_d, correct_option, explanation, source) "
                            + "VALUES (1, 8, 'EASY', 'If a student scores 45 out of 60, what is the percentage?', '75%', '70%', '80%', '65%', 'A', 'Percentage = (45 / 60) * 100 = 75%.', 'BANK');");
        }

        DatabaseManager dbManager = new DatabaseManager(dbPath);
        assertEquals(2, dbManager.getUserVersion());
        dbManager.initialize();
        assertEquals(3, dbManager.getUserVersion());

        try (Connection conn = dbManager.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT topic, skill_type FROM questions WHERE id = 1")) {
            assertTrue(rs.next());
            assertEquals("Percentages", rs.getString("topic"));
            assertEquals("CALCULATION", rs.getString("skill_type"));
        }
    }

    private static String loadSchemaV1() throws Exception {
        for (String ref : List.of("before-ai", "dc69e34")) {
            Process process = new ProcessBuilder("git", "show", ref + ":src/main/resources/db/schema.sql").start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
            if (process.waitFor() == 0 && !sb.isEmpty()) {
                return sb.toString();
            }
        }
        throw new IllegalStateException("Could not load v1 schema from git history");
    }
}
