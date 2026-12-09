package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-07 Sentence completion - data access layer tests without a database (Haroon Noor, 24F-3084).
 * Checks the Abstract Factory creates the MySQL DAO for this use case, and that the DAL facade
 * passes every sentence-completion call to the DAO it was given (stub DAOs from StubDAOFactory).
 */
class SentenceCompletionQuestionDALFacadeTest {

    private static final String CHAPTER = "ch-1";

    private StubDAOFactory stubs;
    private IDALFacade dal;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
    }

    private static SentenceCompletionQuestionDTO question(String id, int order, String prompt) {
        return new SentenceCompletionQuestionDTO(id, CHAPTER, order, prompt, "من ___ هستم.", "دانشجو",
                Arrays.asList("معلم"));
    }

    @Test
    void mySQLFactory_createsTheMySQLSentenceCompletionDAO() {
        assertTrue(new MySQLDAOFactory().createSentenceCompletionQuestionDAO()
                instanceof MySQLSentenceCompletionQuestionDAO);
    }

    @Test
    void add_isPassedToTheSentenceCompletionDAO() throws DALException {
        dal.addSentenceCompletionQuestion(question("q1", 1, "خالی جگہ پُر کریں"));

        assertTrue(stubs.questionDAO.rows.get("q1") instanceof SentenceCompletionQuestionDTO);
    }

    @Test
    void getById_returnsTheSentenceAndAnswers() throws DALException {
        dal.addSentenceCompletionQuestion(question("q1", 1, "خالی جگہ پُر کریں"));

        SentenceCompletionQuestionDTO loaded = dal.getSentenceCompletionQuestionById("q1");

        assertEquals("خالی جگہ پُر کریں", loaded.getPrompt());
        assertEquals("من ___ هستم.", loaded.getSentence());
        assertEquals(Arrays.asList("دانشجو", "معلم"), loaded.getAcceptedAnswers());
    }

    @Test
    void getByChapter_returnsTheQuestionsInTheirOrder() throws DALException {
        dal.addSentenceCompletionQuestion(question("q2", 2, "second"));
        dal.addSentenceCompletionQuestion(question("q1", 1, "first"));

        List<SentenceCompletionQuestionDTO> loaded = dal.getSentenceCompletionQuestionsByChapter(CHAPTER);

        assertEquals(2, loaded.size());
        assertEquals("q1", loaded.get(0).getId());
        assertEquals("q2", loaded.get(1).getId());
    }

    @Test
    void update_isPassedToTheDAO() throws DALException {
        dal.addSentenceCompletionQuestion(question("q1", 1, "old"));

        assertTrue(dal.updateSentenceCompletionQuestion(question("q1", 1, "new")));
        assertEquals("new", stubs.questionDAO.rows.get("q1").getPrompt());
    }

    @Test
    void delete_isPassedToTheDAO() throws DALException {
        dal.addSentenceCompletionQuestion(question("q1", 1, "prompt"));

        assertTrue(dal.deleteSentenceCompletionQuestion("q1"));
        assertNull(dal.getSentenceCompletionQuestionById("q1"));
        assertFalse(dal.deleteSentenceCompletionQuestion("q1"));
    }

    @Test
    void commonQuestionDAO_seesTheSentenceCompletionQuestionWithItsType() throws DALException {
        dal.addSentenceCompletionQuestion(question("q1", 1, "prompt"));

        List<QuestionDTO> all = dal.getQuestionsByChapter(CHAPTER);

        assertEquals(1, all.size());
        assertEquals(ExerciseType.SENTENCE_COMPLETION, all.get(0).getExerciseType());
    }
}
