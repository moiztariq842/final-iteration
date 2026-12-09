package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-09 Persian typing - data access layer tests without a database (Muhammad Ahmed, 24F-3080).
 * Checks the Abstract Factory creates the MySQL DAO for this use case, and that the DAL facade
 * passes every Persian-typing call to the DAO it was given (stub DAOs from StubDAOFactory).
 */
class PersianTypingQuestionDALFacadeTest {

    private static final String CHAPTER = "ch-1";

    private StubDAOFactory stubs;
    private IDALFacade dal;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
    }

    private static PersianTypingQuestionDTO question(String id, int order, String prompt) {
        return new PersianTypingQuestionDTO(id, CHAPTER, order, prompt, "کتاب", Arrays.asList("کتابها"));
    }

    @Test
    void mySQLFactory_createsTheMySQLPersianTypingDAO() {
        assertTrue(new MySQLDAOFactory().createPersianTypingQuestionDAO() instanceof MySQLPersianTypingQuestionDAO);
    }

    @Test
    void add_isPassedToThePersianTypingDAO() throws DALException {
        dal.addPersianTypingQuestion(question("q1", 1, "«کتاب» لکھیں"));
        assertTrue(stubs.questionDAO.rows.get("q1") instanceof PersianTypingQuestionDTO);
    }

    @Test
    void getById_returnsTheModelAnswerAndAlternatives() throws DALException {
        dal.addPersianTypingQuestion(question("q1", 1, "«کتاب» لکھیں"));
        PersianTypingQuestionDTO loaded = dal.getPersianTypingQuestionById("q1");
        assertEquals("«کتاب» لکھیں", loaded.getPrompt());
        assertEquals(Arrays.asList("کتاب", "کتابها"), loaded.getAcceptedAnswers());
    }

    @Test
    void getByChapter_returnsTheQuestionsInTheirOrder() throws DALException {
        dal.addPersianTypingQuestion(question("q2", 2, "second"));
        dal.addPersianTypingQuestion(question("q1", 1, "first"));
        List<PersianTypingQuestionDTO> loaded = dal.getPersianTypingQuestionsByChapter(CHAPTER);
        assertEquals("q1", loaded.get(0).getId());
        assertEquals("q2", loaded.get(1).getId());
    }

    @Test
    void update_isPassedToTheDAO() throws DALException {
        dal.addPersianTypingQuestion(question("q1", 1, "old"));
        assertTrue(dal.updatePersianTypingQuestion(question("q1", 1, "new")));
        assertEquals("new", stubs.questionDAO.rows.get("q1").getPrompt());
    }

    @Test
    void delete_isPassedToTheDAO() throws DALException {
        dal.addPersianTypingQuestion(question("q1", 1, "prompt"));
        assertTrue(dal.deletePersianTypingQuestion("q1"));
        assertNull(dal.getPersianTypingQuestionById("q1"));
        assertFalse(dal.deletePersianTypingQuestion("q1"));
    }

    @Test
    void commonQuestionDAO_seesThePersianTypingQuestionWithItsType() throws DALException {
        dal.addPersianTypingQuestion(question("q1", 1, "prompt"));
        QuestionDTO common = dal.getQuestionsByChapter(CHAPTER).get(0);
        assertEquals(ExerciseType.PERSIAN_TYPING, common.getExerciseType());
    }
}
