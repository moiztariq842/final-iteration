package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of IVocabularyMatchingQuestionDAO (UC-06).
 * The question row and its pairs are always written in one transaction.
 */
public class MySQLVocabularyMatchingQuestionDAO extends AbstractMySQLQuestionDAO
        implements IVocabularyMatchingQuestionDAO {

    private static final ExerciseType TYPE = ExerciseType.VOCABULARY_MATCHING;
    private static final String INSERT_PAIR =
            "INSERT INTO question_pairs (id, question_id, pair_order, left_item, right_item) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_PAIRS =
            "SELECT id, left_item, right_item FROM question_pairs WHERE question_id = ? ORDER BY pair_order";

    public MySQLVocabularyMatchingQuestionDAO(DatabaseConnection database) {
        super(database);
    }

    @Override
    public void addVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) throws DALException {
        try {
            inTransaction(conn -> {
                insertQuestionRow(conn, question, null);
                insertPairs(conn, question);
                return null;
            });
        } catch (SQLException e) {
            throw new DALException("Could not insert vocabulary-matching question " + question.getId(), e);
        }
    }

    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestionsByChapter(String chapterId)
            throws DALException {
        List<VocabularyMatchingQuestionDTO> questions = new ArrayList<VocabularyMatchingQuestionDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            for (QuestionRow row : readQuestionRows(conn, chapterId, TYPE)) {
                questions.add(toQuestion(conn, row));
            }
        } catch (SQLException e) {
            throw new DALException("Could not load vocabulary-matching questions of chapter " + chapterId, e);
        }
        return questions;
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestionById(String questionId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            QuestionRow row = readQuestionRow(conn, questionId, TYPE);
            return row == null ? null : toQuestion(conn, row);
        } catch (SQLException e) {
            throw new DALException("Could not load vocabulary-matching question " + questionId, e);
        }
    }

    @Override
    public boolean updateVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) throws DALException {
        try {
            return inTransaction(conn -> {
                if (!updateQuestionRow(conn, question, null)) {
                    return Boolean.FALSE;
                }
                deleteChildRows(conn, TABLE_PAIRS, question.getId());
                insertPairs(conn, question);
                return Boolean.TRUE;
            });
        } catch (SQLException e) {
            throw new DALException("Could not update vocabulary-matching question " + question.getId(), e);
        }
    }

    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId) throws DALException {
        try {
            return inTransaction(conn -> {
                deleteChildRows(conn, TABLE_PAIRS, questionId);
                return deleteQuestionRow(conn, questionId, TYPE);
            });
        } catch (SQLException e) {
            throw new DALException("Could not delete vocabulary-matching question " + questionId, e);
        }
    }

    private void insertPairs(Connection conn, VocabularyMatchingQuestionDTO question) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_PAIR)) {
            List<MatchingPairDTO> pairs = question.getPairs();
            for (int i = 0; i < pairs.size(); i++) {
                MatchingPairDTO pair = pairs.get(i);
                ps.setString(1, pair.getId());
                ps.setString(2, question.getId());
                ps.setInt(3, i + 1);
                ps.setString(4, pair.getLeftItem());
                ps.setString(5, pair.getRightItem());
                ps.executeUpdate();
            }
        }
    }

    private VocabularyMatchingQuestionDTO toQuestion(Connection conn, QuestionRow row) throws SQLException {
        List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_PAIRS)) {
            ps.setString(1, row.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pairs.add(new MatchingPairDTO(rs.getString("id"), rs.getString("left_item"),
                            rs.getString("right_item")));
                }
            }
        }
        return withVersion(row, new VocabularyMatchingQuestionDTO(row.id, row.chapterId, row.displayOrder, row.prompt, pairs));
    }
}
