package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.QuestionDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Shared JDBC code for the question DAOs (Iteration 2), so the same SQL for the
 * "questions" table is not repeated in every question DAO.
 *
 * A question is stored as one row in "questions" (common data, SRS 6.2) plus child rows:
 *   question_options  - multiple choice
 *   question_pairs    - vocabulary matching
 *   question_answers  - sentence completion and translation (model + alternatives)
 * Every change to a question runs in ONE transaction, so a question is never saved
 * half-way (BR-14, NFR-RL-02).
 */
public abstract class AbstractMySQLQuestionDAO {

    protected static final String TABLE_OPTIONS = "question_options";
    protected static final String TABLE_PAIRS = "question_pairs";
    protected static final String TABLE_ANSWERS = "question_answers";

    private static final String QUESTION_COLUMNS =
            "SELECT id, chapter_id, exercise_type, display_order, prompt, body_text, version FROM questions";
    private static final String SELECT_BY_CHAPTER_AND_TYPE =
            QUESTION_COLUMNS + " WHERE chapter_id = ? AND exercise_type = ? ORDER BY display_order";
    private static final String SELECT_BY_ID_AND_TYPE = QUESTION_COLUMNS + " WHERE id = ? AND exercise_type = ?";
    private static final String INSERT_QUESTION =
            "INSERT INTO questions (id, chapter_id, exercise_type, display_order, prompt, body_text)"
            + " VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_QUESTION =
            "UPDATE questions SET prompt = ?, body_text = ?, version = version + 1"
            + " WHERE id = ? AND exercise_type = ? AND version = ?";   // Iteration 4: optimistic locking
    private static final String DELETE_QUESTION = "DELETE FROM questions WHERE id = ? AND exercise_type = ?";
    private static final String INSERT_ANSWER =
            "INSERT INTO question_answers (id, question_id, answer_order, answer_text, is_model) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_ANSWERS =
            "SELECT answer_text FROM question_answers WHERE question_id = ? ORDER BY answer_order";

    protected final DatabaseConnection database;

    protected AbstractMySQLQuestionDAO(DatabaseConnection database) {
        this.database = database;
    }

    /** Work that must run inside one database transaction. */
    protected interface TransactionWork<T> {
        T run(Connection conn) throws SQLException;
    }

    /**
     * Runs the work in a transaction: commit if it succeeds, roll back if anything fails.
     * Iteration 4: the work gets its own connection, which is closed at the end (connection per operation).
     */
    protected <T> T inTransaction(TransactionWork<T> work) throws SQLException {
        try (Connection conn = database.getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** One row of the "questions" table. body_text holds the sentence (UC-07) or source text (UC-08). */
    protected static class QuestionRow {
        String id;
        String chapterId;
        int displayOrder;
        String prompt;
        String bodyText;
        int version;        // Iteration 4: optimistic locking
    }

    /** Iteration 4: copies the row version into the DTO built from the row. */
    protected static <Q extends QuestionDTO> Q withVersion(QuestionRow row, Q question) {
        question.setVersion(row.version);
        return question;
    }

    protected List<QuestionRow> readQuestionRows(Connection conn, String chapterId, ExerciseType type)
            throws SQLException {
        List<QuestionRow> rows = new ArrayList<QuestionRow>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_CHAPTER_AND_TYPE)) {
            ps.setString(1, chapterId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(toRow(rs));
                }
            }
        }
        return rows;
    }

    /** @return the row, or null when no question of this type has the id */
    protected QuestionRow readQuestionRow(Connection conn, String questionId, ExerciseType type)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID_AND_TYPE)) {
            ps.setString(1, questionId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toRow(rs) : null;
            }
        }
    }

    protected void insertQuestionRow(Connection conn, QuestionDTO question, String bodyText) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_QUESTION)) {
            ps.setString(1, question.getId());
            ps.setString(2, question.getChapterId());
            ps.setString(3, question.getExerciseType().name());
            ps.setInt(4, question.getDisplayOrder());
            ps.setString(5, question.getPrompt());
            ps.setString(6, bodyText);
            ps.executeUpdate();
        }
    }

    /**
     * Updates prompt and body text (the display order is changed only by reordering).
     * Iteration 4: only when the row still has the question's version; on success the version goes up by one
     * in the row AND in the DTO. Returns false when the row is gone or another client saved it first.
     */
    protected boolean updateQuestionRow(Connection conn, QuestionDTO question, String bodyText) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(UPDATE_QUESTION)) {
            ps.setString(1, question.getPrompt());
            ps.setString(2, bodyText);
            ps.setString(3, question.getId());
            ps.setString(4, question.getExerciseType().name());
            ps.setInt(5, question.getVersion());
            boolean updated = ps.executeUpdate() > 0;
            if (updated) {
                question.setVersion(question.getVersion() + 1);
            }
            return updated;
        }
    }

    protected boolean deleteQuestionRow(Connection conn, String questionId, ExerciseType type) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(DELETE_QUESTION)) {
            ps.setString(1, questionId);
            ps.setString(2, type.name());
            return ps.executeUpdate() > 0;
        }
    }

    /** Deletes the child rows of a question. childTable is always one of the TABLE_ constants. */
    protected void deleteChildRows(Connection conn, String childTable, String questionId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + childTable + " WHERE question_id = ?")) {
            ps.setString(1, questionId);
            ps.executeUpdate();
        }
    }

    /** Saves the model answer (order 0) followed by the alternatives in their order (BR-10). */
    protected void insertAnswers(Connection conn, String questionId, String modelAnswer, List<String> alternatives)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_ANSWER)) {
            insertAnswer(ps, questionId, 0, modelAnswer, true);
            for (int i = 0; i < alternatives.size(); i++) {
                insertAnswer(ps, questionId, i + 1, alternatives.get(i), false);
            }
        }
    }

    /** @return all accepted answers in order; the first one is the model answer */
    protected List<String> readAnswers(Connection conn, String questionId) throws SQLException {
        List<String> answers = new ArrayList<String>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_ANSWERS)) {
            ps.setString(1, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    answers.add(rs.getString("answer_text"));
                }
            }
        }
        return answers;
    }

    private void insertAnswer(PreparedStatement ps, String questionId, int order, String text, boolean model)
            throws SQLException {
        ps.setString(1, UUID.randomUUID().toString());
        ps.setString(2, questionId);
        ps.setInt(3, order);
        ps.setString(4, text);
        ps.setBoolean(5, model);
        ps.executeUpdate();
    }

    private static QuestionRow toRow(ResultSet rs) throws SQLException {
        QuestionRow row = new QuestionRow();
        row.id = rs.getString("id");
        row.chapterId = rs.getString("chapter_id");
        row.displayOrder = rs.getInt("display_order");
        row.prompt = rs.getString("prompt");
        row.bodyText = rs.getString("body_text");
        row.version = rs.getInt("version");
        return row;
    }
}
