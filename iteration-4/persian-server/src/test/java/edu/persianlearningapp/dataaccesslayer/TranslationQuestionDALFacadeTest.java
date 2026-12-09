package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-08 Translation - data access layer tests without a database (Muhammad Ahmed, 24F-3080).
 * Checks the Abstract Factory creates the MySQL DAO for this use case, and that the DAL facade
 * passes every translation call to the DAO it was given (stub DAOs from StubDAOFactory).
 */
class TranslationQuestionDALFacadeTest {

    private static final String CHAPTER = "ch-1";

    private StubDAOFactory stubs;
    private IDALFacade dal;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
    }

    private static TranslationQuestionDTO question(String id, int order, String prompt) {
        return new TranslationQuestionDTO(id, CHAPTER, order, prompt, "سلام", "السلام علیکم", Arrays.asList("ہیلو"));
    }

    @Test
    void mySQLFactory_createsTheMySQLTranslationDAO() {
        assertTrue(new MySQLDAOFactory().createTranslationQuestionDAO() instanceof MySQLTranslationQuestionDAO);
    }

    @Test
    void add_isPassedToTheTranslationDAO() throws DALException {
        dal.addTranslationQuestion(question("q1", 1, "اردو میں ترجمہ کریں"));

        assertTrue(stubs.questionDAO.rows.get("q1") instanceof TranslationQuestionDTO);
    }

    @Test
    void getById_returnsTheSourceTextAndTranslations() throws DALException {
        dal.addTranslationQuestion(question("q1", 1, "اردو میں ترجمہ کریں"));

        TranslationQuestionDTO loaded = dal.getTranslationQuestionById("q1");

        assertEquals("اردو میں ترجمہ کریں", loaded.getPrompt());
        assertEquals("سلام", loaded.getSourceText());
        assertEquals(Arrays.asList("السلام علیکم", "ہیلو"), loaded.getAcceptedAnswers());
    }

    @Test
    void getByChapter_returnsTheQuestionsInTheirOrder() throws DALException {
        dal.addTranslationQuestion(question("q2", 2, "second"));
        dal.addTranslationQuestion(question("q1", 1, "first"));

        List<TranslationQuestionDTO> loaded = dal.getTranslationQuestionsByChapter(CHAPTER);

        assertEquals(2, loaded.size());
        assertEquals("q1", loaded.get(0).getId());
        assertEquals("q2", loaded.get(1).getId());
    }

    @Test
    void update_isPassedToTheDAO() throws DALException {
        dal.addTranslationQuestion(question("q1", 1, "old"));

        assertTrue(dal.updateTranslationQuestion(question("q1", 1, "new")));
        assertEquals("new", stubs.questionDAO.rows.get("q1").getPrompt());
    }

    @Test
    void delete_isPassedToTheDAO() throws DALException {
        dal.addTranslationQuestion(question("q1", 1, "prompt"));

        assertTrue(dal.deleteTranslationQuestion("q1"));
        assertNull(dal.getTranslationQuestionById("q1"));
        assertFalse(dal.deleteTranslationQuestion("q1"));
    }

    @Test
    void commonQuestionDAO_seesTheTranslationQuestionWithItsType() throws DALException {
        dal.addTranslationQuestion(question("q1", 1, "prompt"));

        List<QuestionDTO> all = dal.getQuestionsByChapter(CHAPTER);

        assertEquals(1, all.size());
        assertEquals(ExerciseType.TRANSLATION, all.get(0).getExerciseType());
    }
}
