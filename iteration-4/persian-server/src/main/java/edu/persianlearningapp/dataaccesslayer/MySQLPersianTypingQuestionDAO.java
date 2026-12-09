package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of IPersianTypingQuestionDAO (UC-09).
 * Reuses the tables of Iteration 2 - no schema change was needed: the common data is one row in
 * "questions" (exercise_type = 'PERSIAN_TYPING', body_text unused), the model answer is
 * question_answers order 0 (is_model = 1) and the alternatives follow in their order.
 * Every change runs in one transaction (NFR-RL-02).
 */
public class MySQLPersianTypingQuestionDAO extends AbstractMySQLQuestionDAO implements IPersianTypingQuestionDAO {

    private static final ExerciseType TYPE = ExerciseType.PERSIAN_TYPING;

    public MySQLPersianTypingQuestionDAO(DatabaseConnection database) {
        super(database);
    }

    @Override
    public void addPersianTypingQuestion(PersianTypingQuestionDTO question) throws DALException {
        try {
            inTransaction(conn -> {
                insertQuestionRow(conn, question, null);
                insertAnswers(conn, question.getId(), question.getModelAnswer(), question.getAlternativeAnswers());
                return null;
            });
        } catch (SQLException e) {
            throw new DALException("Could not insert Persian-typing question " + question.getId(), e);
        }
    }

    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestionsByChapter(String chapterId) throws DALException {
        List<PersianTypingQuestionDTO> questions = new ArrayList<PersianTypingQuestionDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            for (QuestionRow row : readQuestionRows(conn, chapterId, TYPE)) {
                questions.add(toQuestion(conn, row));
            }
        } catch (SQLException e) {
            throw new DALException("Could not load Persian-typing questions of chapter " + chapterId, e);
        }
        return questions;
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestionById(String questionId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            QuestionRow row = readQuestionRow(conn, questionId, TYPE);
            return row == null ? null : toQuestion(conn, row);
        } catch (SQLException e) {
            throw new DALException("Could not load Persian-typing question " + questionId, e);
        }
    }

    @Override
    public boolean updatePersianTypingQuestion(PersianTypingQuestionDTO question) throws DALException {
        try {
            return inTransaction(conn -> {
                if (!updateQuestionRow(conn, question, null)) {
                    return Boolean.FALSE;
                }
                deleteChildRows(conn, TABLE_ANSWERS, question.getId());
                insertAnswers(conn, question.getId(), question.getModelAnswer(), question.getAlternativeAnswers());
                return Boolean.TRUE;
            });
        } catch (SQLException e) {
            throw new DALException("Could not update Persian-typing question " + question.getId(), e);
        }
    }

    @Override
    public boolean deletePersianTypingQuestion(String questionId) throws DALException {
        try {
            return inTransaction(conn -> {
                deleteChildRows(conn, TABLE_ANSWERS, questionId);
                return deleteQuestionRow(conn, questionId, TYPE);
            });
        } catch (SQLException e) {
            throw new DALException("Could not delete Persian-typing question " + questionId, e);
        }
    }

    private PersianTypingQuestionDTO toQuestion(Connection conn, QuestionRow row) throws SQLException {
        List<String> answers = readAnswers(conn, row.id);
        String model = answers.isEmpty() ? null : answers.get(0);
        List<String> alternatives = answers.size() <= 1
                ? new ArrayList<String>() : new ArrayList<String>(answers.subList(1, answers.size()));
        return withVersion(row, new PersianTypingQuestionDTO(row.id, row.chapterId, row.displayOrder, row.prompt, model, alternatives));
    }
}
