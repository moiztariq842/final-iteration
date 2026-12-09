package edu.persianlearningapp.dataaccesslayer;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * SINGLETON PATTERN - one shared place that knows how to reach the MySQL database.
 *
 * Settings are read from db.properties (DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD).
 * A Java system property or environment variable with the same name overrides the file.
 * On the first connection the tables are created if they do not exist yet.
 *
 * Iteration 4 (WP-02, Wabil Rehman): CONNECTION PER OPERATION. Up to Iteration 3 the whole program shared one
 * open Connection. On the server several RMI threads (one per client call) run at the same time, and one
 * JDBC Connection must not be used by two threads at once (their transactions would mix). Now every call to
 * getConnection() opens a NEW connection that the DAO closes with try-with-resources when its operation
 * ends, so each operation has its own connection and nothing is left open (SRS: release resources after
 * each operation). Only the one-time table setup is synchronized.
 */
public final class DatabaseConnection {

    private static final String PROPERTIES_FILE = "db.properties";

    /** Iteration 4: the tables whose rows carry a version number (optimistic locking). */
    private static final String[] VERSIONED_TABLES = {"chapters", "glossary_entries", "questions"};

    /** Same tables as database/schema.sql. utf8mb4 keeps Persian and Urdu text exactly (FR-CS-07). */
    private static final String[] CREATE_TABLES = {
        "CREATE TABLE IF NOT EXISTS chapters ("
            + " id VARCHAR(36) NOT NULL,"
            + " title VARCHAR(255) NOT NULL,"
            + " version INT NOT NULL DEFAULT 0,"
            + " created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),"
            + " PRIMARY KEY (id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS chapter_components ("
            + " id VARCHAR(36) NOT NULL,"
            + " chapter_id VARCHAR(36) NOT NULL,"
            + " component_type VARCHAR(40) NOT NULL,"
            + " sort_order INT NOT NULL,"
            + " PRIMARY KEY (id),"
            + " UNIQUE KEY uq_chapter_component (chapter_id, component_type),"
            + " KEY idx_component_order (chapter_id, sort_order),"
            + " CONSTRAINT fk_component_chapter FOREIGN KEY (chapter_id)"
            + "   REFERENCES chapters (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS component_contents ("
            + " component_id VARCHAR(36) NOT NULL,"
            + " content LONGTEXT NOT NULL,"
            + " PRIMARY KEY (component_id),"
            + " CONSTRAINT fk_content_component FOREIGN KEY (component_id)"
            + "   REFERENCES chapter_components (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS glossary_entries ("
            + " id VARCHAR(36) NOT NULL,"
            + " chapter_id VARCHAR(36) NOT NULL,"
            + " persian_word VARCHAR(255) NOT NULL,"
            + " urdu_meaning VARCHAR(500) NOT NULL,"
            + " version INT NOT NULL DEFAULT 0,"
            + " created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),"
            + " PRIMARY KEY (id),"
            + " KEY idx_glossary_chapter (chapter_id),"
            + " CONSTRAINT fk_glossary_chapter FOREIGN KEY (chapter_id)"
            + "   REFERENCES chapters (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        // ---------- Iteration 2: exercises ----------
        "CREATE TABLE IF NOT EXISTS chapter_exercise_types ("
            + " chapter_id VARCHAR(36) NOT NULL,"
            + " exercise_type VARCHAR(30) NOT NULL,"
            + " PRIMARY KEY (chapter_id, exercise_type),"
            + " CONSTRAINT fk_exercise_type_chapter FOREIGN KEY (chapter_id)"
            + "   REFERENCES chapters (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS questions ("
            + " id VARCHAR(36) NOT NULL,"
            + " chapter_id VARCHAR(36) NOT NULL,"
            + " exercise_type VARCHAR(30) NOT NULL,"
            + " display_order INT NOT NULL,"
            + " prompt VARCHAR(1000) NOT NULL,"
            + " body_text TEXT NULL,"
            + " version INT NOT NULL DEFAULT 0,"
            + " PRIMARY KEY (id),"
            + " UNIQUE KEY uq_question_order (chapter_id, display_order),"
            + " CONSTRAINT fk_question_chapter FOREIGN KEY (chapter_id)"
            + "   REFERENCES chapters (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS question_options ("
            + " id VARCHAR(36) NOT NULL,"
            + " question_id VARCHAR(36) NOT NULL,"
            + " option_order INT NOT NULL,"
            + " option_text VARCHAR(500) NOT NULL,"
            + " is_correct TINYINT(1) NOT NULL,"
            + " PRIMARY KEY (id),"
            + " KEY idx_option_question (question_id, option_order),"
            + " CONSTRAINT fk_option_question FOREIGN KEY (question_id)"
            + "   REFERENCES questions (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS question_pairs ("
            + " id VARCHAR(36) NOT NULL,"
            + " question_id VARCHAR(36) NOT NULL,"
            + " pair_order INT NOT NULL,"
            + " left_item VARCHAR(500) NOT NULL,"
            + " right_item VARCHAR(500) NOT NULL,"
            + " PRIMARY KEY (id),"
            + " KEY idx_pair_question (question_id, pair_order),"
            + " CONSTRAINT fk_pair_question FOREIGN KEY (question_id)"
            + "   REFERENCES questions (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci",

        "CREATE TABLE IF NOT EXISTS question_answers ("
            + " id VARCHAR(36) NOT NULL,"
            + " question_id VARCHAR(36) NOT NULL,"
            + " answer_order INT NOT NULL,"
            + " answer_text VARCHAR(1000) NOT NULL,"
            + " is_model TINYINT(1) NOT NULL,"
            + " PRIMARY KEY (id),"
            + " KEY idx_answer_question (question_id, answer_order),"
            + " CONSTRAINT fk_answer_question FOREIGN KEY (question_id)"
            + "   REFERENCES questions (id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
    };

    private static DatabaseConnection instance;

    private final String url;
    private final String user;
    private final String password;
    private volatile boolean tablesReady;   // Iteration 4: the tables are checked once per server run

    /** Private constructor: other classes must use getInstance(). */
    private DatabaseConnection() {
        Properties file = loadPropertiesFile();
        String host = setting(file, "DB_HOST", "localhost");
        String port = setting(file, "DB_PORT", "3306");
        String name = setting(file, "DB_NAME", "persian_app");
        this.user = setting(file, "DB_USER", "root");
        this.password = setting(file, "DB_PASSWORD", "");
        this.url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?useUnicode=true&characterEncoding=UTF-8&useSSL=false"
                + "&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&createDatabaseIfNotExist=true";
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Iteration 4: opens a NEW connection for one operation. The caller MUST close it - every DAO does
     * this with try (Connection conn = database.getConnection()) { ... }.
     * The first call also creates missing tables and adds the Iteration 4 version columns.
     */
    public Connection getConnection() throws SQLException {
        DriverManager.setLoginTimeout(5);
        Connection connection = DriverManager.getConnection(url, user, password);
        if (!tablesReady) {
            try {
                prepareTables(connection);
            } catch (SQLException e) {
                connection.close();
                throw e;
            }
        }
        return connection;
    }

    /** Iteration 4: nothing stays open between operations, so there is nothing to close. Kept for old callers. */
    public void close() {
        // every connection is closed by the operation that opened it
    }

    private synchronized void prepareTables(Connection conn) throws SQLException {
        if (tablesReady) {
            return;
        }
        createTablesIfMissing(conn);
        addVersionColumnsIfMissing(conn);
        tablesReady = true;
    }

    /**
     * Iteration 4: optimistic locking needs a "version" column in the three tables that can be edited by two
     * administrators at once. A database made by Iteration 1-3 does not have it yet, so it is added here
     * (existing rows start at version 0). New databases get it from CREATE TABLE.
     */
    private void addVersionColumnsIfMissing(Connection conn) throws SQLException {
        for (String table : VERSIONED_TABLES) {
            boolean exists;
            try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, table, "version")) {
                exists = rs.next();
            }
            if (!exists) {
                try (Statement statement = conn.createStatement()) {
                    statement.execute("ALTER TABLE " + table + " ADD COLUMN version INT NOT NULL DEFAULT 0");
                }
            }
        }
    }

    private void createTablesIfMissing(Connection conn) throws SQLException {
        try (Statement statement = conn.createStatement()) {
            for (String sql : CREATE_TABLES) {
                statement.execute(sql);
            }
        }
    }

    private static Properties loadPropertiesFile() {
        Properties properties = new Properties();
        try (InputStream in = new FileInputStream(PROPERTIES_FILE)) {
            properties.load(in);
        } catch (IOException fileMissing) {
            // no db.properties: defaults below are used
        }
        return properties;
    }

    private static String setting(Properties file, String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            value = System.getenv(key);
        }
        if (value == null || value.trim().isEmpty()) {
            value = file.getProperty(key);
        }
        if (value == null) {
            return defaultValue;
        }
        return value.trim();
    }
}
