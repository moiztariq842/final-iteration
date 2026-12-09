package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.AnswerOptionDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of IMultipleChoiceQuestionDAO (UC-05).
 * The question row and its options are always written in one transaction.
 */
public class MySQLMultipleChoiceQuestionDAO extends AbstractMySQLQuestionDAO implements IMultipleChoiceQuestionDAO {

    private static final ExerciseType TYPE = ExerciseType.MULTIPLE_CHOICE;
    private static final String INSERT_OPTION =
            "INSERT INTO question_options (id, question_id, option_order, option_text, is_correct)"
            + " VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_OPTIONS =
            "SELECT id, option_text, is_correct FROM question_options WHERE question_id = ? ORDER BY option_order";

    public MySQLMultipleChoiceQuestionDAO(DatabaseConnection database) {
        super(database);
    }

    @Override
    public void addMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) throws DALException {
        try {
            inTransaction(conn -> {
                insertQuestionRow(conn, question, null);
                insertOptions(conn, question);
                return null;
            });
        } catch (SQLException e) {
            throw new DALException("Could not insert multiple-choice question " + question.getId(), e);
        }
    }

    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestionsByChapter(String chapterId) throws DALException {
        List<MultipleChoiceQuestionDTO> questions = new ArrayList<MultipleChoiceQuestionDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            for (QuestionRow row : readQuestionRows(conn, chapterId, TYPE)) {
                questions.add(toQuestion(conn, row));
            }
        } catch (SQLException e) {
            throw new DALException("Could not load multiple-choice questions of chapter " + chapterId, e);
        }
        return questions;
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestionById(String questionId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            QuestionRow row = readQuestionRow(conn, questionId, TYPE);
            return row == null ? null : toQuestion(conn, row);
        } catch (SQLException e) {
            throw new DALException("Could not load multiple-choice question " + questionId, e);
        }
    }

    @Override
    public boolean updateMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) throws DALException {
        try {
            return inTransaction(conn -> {
                if (!updateQuestionRow(conn, question, null)) {
                    return Boolean.FALSE;
                }
                deleteChildRows(conn, TABLE_OPTIONS, question.getId());
                insertOptions(conn, question);
                return Boolean.TRUE;
            });
        } catch (SQLException e) {
            throw new DALException("Could not update multiple-choice question " + question.getId(), e);
        }
    }

    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId) throws DALException {
        try {
            return inTransaction(conn -> {
                deleteChildRows(conn, TABLE_OPTIONS, questionId);
                return deleteQuestionRow(conn, questionId, TYPE);
            });
        } catch (SQLException e) {
            throw new DALException("Could not delete multiple-choice question " + questionId, e);
        }
    }

    private void insertOptions(Connection conn, MultipleChoiceQuestionDTO question) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_OPTION)) {
            List<AnswerOptionDTO> options = question.getOptions();
            for (int i = 0; i < options.size(); i++) {
                AnswerOptionDTO option = options.get(i);
                ps.setString(1, option.getId());
                ps.setString(2, question.getId());
                ps.setInt(3, i + 1);
                ps.setString(4, option.getText());
                ps.setBoolean(5, option.isCorrect());
                ps.executeUpdate();
            }
        }
    }

    private MultipleChoiceQuestionDTO toQuestion(Connection conn, QuestionRow row) throws SQLException {
        List<AnswerOptionDTO> options = new ArrayList<AnswerOptionDTO>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_OPTIONS)) {
            ps.setString(1, row.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    options.add(new AnswerOptionDTO(rs.getString("id"), rs.getString("option_text"),
                            rs.getBoolean("is_correct")));
                }
            }
        }
        return withVersion(row, new MultipleChoiceQuestionDTO(row.id, row.chapterId, row.displayOrder, row.prompt, options));
    }
}
