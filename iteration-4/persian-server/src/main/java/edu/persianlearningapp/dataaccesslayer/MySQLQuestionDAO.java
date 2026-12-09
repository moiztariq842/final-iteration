package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.QuestionDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of IQuestionDAO: the question sequence of a chapter (all types).
 */
public class MySQLQuestionDAO extends AbstractMySQLQuestionDAO implements IQuestionDAO {

    private static final String SELECT_BY_CHAPTER =
            "SELECT id, chapter_id, exercise_type, display_order, prompt FROM questions"
            + " WHERE chapter_id = ? ORDER BY display_order";
    private static final String UPDATE_ORDER = "UPDATE questions SET display_order = ? WHERE id = ?";
    private static final String DELETE_BY_CHAPTER = "DELETE FROM questions WHERE chapter_id = ?";

    public MySQLQuestionDAO(DatabaseConnection database) {
        super(database);
    }

    @Override
    public List<QuestionDTO> getQuestionsByChapter(String chapterId) throws DALException {
        List<QuestionDTO> questions = new ArrayList<QuestionDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_CHAPTER)) {
                ps.setString(1, chapterId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        questions.add(new QuestionDTO(rs.getString("id"), rs.getString("chapter_id"),
                                ExerciseType.valueOf(rs.getString("exercise_type")),
                                rs.getInt("display_order"), rs.getString("prompt")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load questions of chapter " + chapterId, e);
        }
        return questions;
    }

    /**
     * Two steps inside one transaction, because (chapter_id, display_order) is UNIQUE:
     * first every question gets a temporary negative order, then its real new order.
     * So two questions never hold the same order, even while swapping.
     */
    @Override
    public void updateQuestionOrders(final List<QuestionDTO> questions) throws DALException {
        try {
            inTransaction(new TransactionWork<Object>() {
                @Override
                public Object run(Connection conn) throws SQLException {
                    try (PreparedStatement ps = conn.prepareStatement(UPDATE_ORDER)) {
                        for (QuestionDTO question : questions) {
                            ps.setInt(1, -question.getDisplayOrder());
                            ps.setString(2, question.getId());
                            ps.executeUpdate();
                        }
                        for (QuestionDTO question : questions) {
                            ps.setInt(1, question.getDisplayOrder());
                            ps.setString(2, question.getId());
                            ps.executeUpdate();
                        }
                    }
                    return null;
                }
            });
        } catch (SQLException e) {
            throw new DALException("Could not save the question order", e);
        }
    }

    @Override
    public void deleteQuestionsByChapter(final String chapterId) throws DALException {
        try {
            inTransaction(new TransactionWork<Object>() {
                @Override
                public Object run(Connection conn) throws SQLException {
                    for (String childTable : new String[] {TABLE_OPTIONS, TABLE_PAIRS, TABLE_ANSWERS}) {
                        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + childTable
                                + " WHERE question_id IN (SELECT id FROM questions WHERE chapter_id = ?)")) {
                            ps.setString(1, chapterId);
                            ps.executeUpdate();
                        }
                    }
                    try (PreparedStatement ps = conn.prepareStatement(DELETE_BY_CHAPTER)) {
                        ps.setString(1, chapterId);
                        ps.executeUpdate();
                    }
                    return null;
                }
            });
        } catch (SQLException e) {
            throw new DALException("Could not delete questions of chapter " + chapterId, e);
        }
    }
}
