package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.TranslationQuestionDTO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of ITranslationQuestionDAO (UC-08).
 * The source text is stored in questions.body_text (utf8mb4, so Persian and Urdu are kept
 * exactly, FR-TR-06); the model translation and alternatives are stored in question_answers.
 */
public class MySQLTranslationQuestionDAO extends AbstractMySQLQuestionDAO implements ITranslationQuestionDAO {

    private static final ExerciseType TYPE = ExerciseType.TRANSLATION;

    public MySQLTranslationQuestionDAO(DatabaseConnection database) {
        super(database);
    }

    @Override
    public void addTranslationQuestion(TranslationQuestionDTO question) throws DALException {
        try {
            inTransaction(conn -> {
                insertQuestionRow(conn, question, question.getSourceText());
                insertAnswers(conn, question.getId(), question.getModelTranslation(),
                        question.getAlternativeTranslations());
                return null;
            });
        } catch (SQLException e) {
            throw new DALException("Could not insert translation question " + question.getId(), e);
        }
    }

    @Override
    public List<TranslationQuestionDTO> getTranslationQuestionsByChapter(String chapterId) throws DALException {
        List<TranslationQuestionDTO> questions = new ArrayList<TranslationQuestionDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            for (QuestionRow row : readQuestionRows(conn, chapterId, TYPE)) {
                questions.add(toQuestion(conn, row));
            }
        } catch (SQLException e) {
            throw new DALException("Could not load translation questions of chapter " + chapterId, e);
        }
        return questions;
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestionById(String questionId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            QuestionRow row = readQuestionRow(conn, questionId, TYPE);
            return row == null ? null : toQuestion(conn, row);
        } catch (SQLException e) {
            throw new DALException("Could not load translation question " + questionId, e);
        }
    }

    @Override
    public boolean updateTranslationQuestion(TranslationQuestionDTO question) throws DALException {
        try {
            return inTransaction(conn -> {
                if (!updateQuestionRow(conn, question, question.getSourceText())) {
                    return Boolean.FALSE;
                }
                deleteChildRows(conn, TABLE_ANSWERS, question.getId());
                insertAnswers(conn, question.getId(), question.getModelTranslation(),
                        question.getAlternativeTranslations());
                return Boolean.TRUE;
            });
        } catch (SQLException e) {
            throw new DALException("Could not update translation question " + question.getId(), e);
        }
    }

    @Override
    public boolean deleteTranslationQuestion(String questionId) throws DALException {
        try {
            return inTransaction(conn -> {
                deleteChildRows(conn, TABLE_ANSWERS, questionId);
                return deleteQuestionRow(conn, questionId, TYPE);
            });
        } catch (SQLException e) {
            throw new DALException("Could not delete translation question " + questionId, e);
        }
    }

    private TranslationQuestionDTO toQuestion(Connection conn, QuestionRow row) throws SQLException {
        List<String> answers = readAnswers(conn, row.id);
        String model = answers.isEmpty() ? null : answers.get(0);
        List<String> alternatives = answers.size() <= 1
                ? new ArrayList<String>() : new ArrayList<String>(answers.subList(1, answers.size()));
        return withVersion(row, new TranslationQuestionDTO(row.id, row.chapterId, row.displayOrder, row.prompt,
                row.bodyText, model, alternatives));
    }
}
