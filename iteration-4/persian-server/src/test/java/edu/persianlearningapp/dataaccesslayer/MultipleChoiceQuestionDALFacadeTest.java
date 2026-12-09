package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.AnswerOptionDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-05 Multiple choice - data access layer tests without a database (Moiz Tariq, 24F-3042).
 * Checks the Abstract Factory creates the MySQL DAO for this use case, and that the DAL facade
 * passes every multiple-choice call to the DAO it was given (stub DAOs from StubDAOFactory).
 */
class MultipleChoiceQuestionDALFacadeTest {

    private static final String CHAPTER = "ch-1";

    private StubDAOFactory stubs;
    private IDALFacade dal;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
    }

    private static MultipleChoiceQuestionDTO question(String id, int order, String prompt) {
        return new MultipleChoiceQuestionDTO(id, CHAPTER, order, prompt, Arrays.asList(
                new AnswerOptionDTO(id + "-o1", "سلام", true),
                new AnswerOptionDTO(id + "-o2", "خداحافظ", false)));
    }

    @Test
    void mySQLFactory_createsTheMySQLMultipleChoiceDAO() {
        assertTrue(new MySQLDAOFactory().createMultipleChoiceQuestionDAO() instanceof MySQLMultipleChoiceQuestionDAO);
    }

    @Test
    void add_isPassedToTheMultipleChoiceDAO() throws DALException {
        dal.addMultipleChoiceQuestion(question("q1", 1, "Hello کا مطلب؟"));

        assertTrue(stubs.questionDAO.rows.get("q1") instanceof MultipleChoiceQuestionDTO);
    }

    @Test
    void getById_returnsTheQuestionWithItsOptions() throws DALException {
        dal.addMultipleChoiceQuestion(question("q1", 1, "Hello کا مطلب؟"));

        MultipleChoiceQuestionDTO loaded = dal.getMultipleChoiceQuestionById("q1");

        assertEquals("Hello کا مطلب؟", loaded.getPrompt());
        assertEquals(2, loaded.getOptions().size());
        assertEquals("سلام", loaded.getCorrectOption().getText());
    }

    @Test
    void getByChapter_returnsTheQuestionsInTheirOrder() throws DALException {
        dal.addMultipleChoiceQuestion(question("q2", 2, "second"));
        dal.addMultipleChoiceQuestion(question("q1", 1, "first"));

        List<MultipleChoiceQuestionDTO> loaded = dal.getMultipleChoiceQuestionsByChapter(CHAPTER);

        assertEquals(2, loaded.size());
        assertEquals("q1", loaded.get(0).getId());
        assertEquals("q2", loaded.get(1).getId());
    }

    @Test
    void update_isPassedToTheDAO() throws DALException {
        dal.addMultipleChoiceQuestion(question("q1", 1, "old"));

        assertTrue(dal.updateMultipleChoiceQuestion(question("q1", 1, "new")));
        assertEquals("new", stubs.questionDAO.rows.get("q1").getPrompt());
    }

    @Test
    void delete_isPassedToTheDAO() throws DALException {
        dal.addMultipleChoiceQuestion(question("q1", 1, "prompt"));

        assertTrue(dal.deleteMultipleChoiceQuestion("q1"));
        assertNull(dal.getMultipleChoiceQuestionById("q1"));
        assertFalse(dal.deleteMultipleChoiceQuestion("q1"));
    }

    @Test
    void commonQuestionDAO_seesTheMultipleChoiceQuestionWithItsType() throws DALException {
        dal.addMultipleChoiceQuestion(question("q1", 1, "prompt"));

        List<QuestionDTO> all = dal.getQuestionsByChapter(CHAPTER);

        assertEquals(1, all.size());
        assertEquals(ExerciseType.MULTIPLE_CHOICE, all.get(0).getExerciseType());
    }
}
