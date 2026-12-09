package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;

import org.junit.jupiter.api.Assumptions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * Test helper for the MySQL DAO tests (data access layer).
 *
 * The tests use a SEPARATE database, "persian_app_test" (test.bat passes -DDB_NAME=persian_app_test),
 * so the real "persian_app" data is never changed. MySQL creates the test database and its tables
 * by itself on the first connection.
 *
 * If MySQL is not running, or the connection is not to a "..._test" database, the MySQL tests are
 * SKIPPED (not failed), so test.bat still passes on a computer without MySQL.
 */
public final class MySQLTestDatabase {

    public static final String TEST_DATABASE_NAME = "persian_app_test";

    static {
        // when a MySQL test is the first to use the database (e.g. run alone from Eclipse)
        if (System.getProperty("DB_NAME") == null) {
            System.setProperty("DB_NAME", TEST_DATABASE_NAME);
        }
    }

    private static String skipReason;      // decided once per test run
    private static boolean checked;

    private MySQLTestDatabase() {
    }

    /** @return the shared connection, or skips the calling test when no MySQL test database is available */
    public static synchronized DatabaseConnection connectOrSkip() {
        if (!checked) {
            checked = true;
            skipReason = check(DatabaseConnection.getInstance());
        }
        Assumptions.assumeTrue(skipReason == null, skipReason);
        return DatabaseConnection.getInstance();
    }

    private static String check(DatabaseConnection database) {
        try {
            Connection connection = database.getConnection();
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("SELECT DATABASE()")) {
                String name = rs.next() ? rs.getString(1) : null;
                if (name == null || !name.endsWith("_test")) {
                    return "Connected to database '" + name + "', which is not a test database."
                            + " MySQL tests skipped so real data is never changed (run them with test.bat).";
                }
                return null;
            }
        } catch (SQLException e) {
            return "MySQL is not running - MySQL DAO tests skipped (" + e.getMessage() + ")";
        }
    }

    /** Saves a new chapter for one test; questions need it because of the foreign key. */
    public static ChapterDTO addTestChapter(DatabaseConnection database) throws DALException {
        ChapterDTO chapter = new ChapterDTO(newId(), "آزمائشی باب — test chapter");
        new MySQLChapterDAO(database).addChapter(chapter);
        return chapter;
    }

    /** Deletes the test chapter; ON DELETE CASCADE removes its questions and their child rows. */
    public static void deleteTestChapter(DatabaseConnection database, ChapterDTO chapter) throws DALException {
        if (chapter != null) {
            new MySQLChapterDAO(database).deleteChapter(chapter.getId());
        }
    }

    /** Counts the child rows (options, pairs or answers) of one question. */
    public static int countChildRows(DatabaseConnection database, String table, String questionId)
            throws SQLException {
        try (PreparedStatement ps = database.getConnection().prepareStatement(
                "SELECT COUNT(*) FROM " + table + " WHERE question_id = ?")) {
            ps.setString(1, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }
}
