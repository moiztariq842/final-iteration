package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of ISentenceCompletionQuestionDAO (UC-07).
 * The incomplete sentence is stored in questions.body_text; the model completion and the
 * alternatives are stored in question_answers (model first). One transaction per change.
 */
public class MySQLSentenceCompletionQuestionDAO extends AbstractMySQLQuestionDAO
        implements ISentenceCompletionQuestionDAO {

    private static final ExerciseType TYPE = ExerciseType.SENTENCE_COMPLETION;

    public MySQLSentenceCompletionQuestionDAO(DatabaseConnection database) {
        super(database);
    }

    @Override
    public void addSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) throws DALException {
        try {
            inTransaction(conn -> {
                insertQuestionRow(conn, question, question.getSentence());
                insertAnswers(conn, question.getId(), question.getModelCompletion(),
                        question.getAlternativeCompletions());
                return null;
            });
        } catch (SQLException e) {
            throw new DALException("Could not insert sentence-completion question " + question.getId(), e);
        }
    }

    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestionsByChapter(String chapterId)
            throws DALException {
        List<SentenceCompletionQuestionDTO> questions = new ArrayList<SentenceCompletionQuestionDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            for (QuestionRow row : readQuestionRows(conn, chapterId, TYPE)) {
                questions.add(toQuestion(conn, row));
            }
        } catch (SQLException e) {
            throw new DALException("Could not load sentence-completion questions of chapter " + chapterId, e);
        }
        return questions;
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestionById(String questionId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            QuestionRow row = readQuestionRow(conn, questionId, TYPE);
            return row == null ? null : toQuestion(conn, row);
        } catch (SQLException e) {
            throw new DALException("Could not load sentence-completion question " + questionId, e);
        }
    }

    @Override
    public boolean updateSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) throws DALException {
        try {
            return inTransaction(conn -> {
                if (!updateQuestionRow(conn, question, question.getSentence())) {
                    return Boolean.FALSE;
                }
                deleteChildRows(conn, TABLE_ANSWERS, question.getId());
                insertAnswers(conn, question.getId(), question.getModelCompletion(),
                        question.getAlternativeCompletions());
                return Boolean.TRUE;
            });
        } catch (SQLException e) {
            throw new DALException("Could not update sentence-completion question " + question.getId(), e);
        }
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId) throws DALException {
        try {
            return inTransaction(conn -> {
                deleteChildRows(conn, TABLE_ANSWERS, questionId);
                return deleteQuestionRow(conn, questionId, TYPE);
            });
        } catch (SQLException e) {
            throw new DALException("Could not delete sentence-completion question " + questionId, e);
        }
    }

    private SentenceCompletionQuestionDTO toQuestion(Connection conn, QuestionRow row) throws SQLException {
        List<String> answers = readAnswers(conn, row.id);
        String model = answers.isEmpty() ? null : answers.get(0);
        List<String> alternatives = answers.size() <= 1
                ? new ArrayList<String>() : new ArrayList<String>(answers.subList(1, answers.size()));
        return withVersion(row, new SentenceCompletionQuestionDTO(row.id, row.chapterId, row.displayOrder, row.prompt,
                row.bodyText, model, alternatives));
    }
}
