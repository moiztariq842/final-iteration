package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-06 Vocabulary matching - data access layer tests without a database (Wabil Rehman, 24F-3117).
 * Checks the Abstract Factory creates the MySQL DAO for this use case, and that the DAL facade
 * passes every vocabulary-matching call to the DAO it was given (stub DAOs from StubDAOFactory).
 */
class VocabularyMatchingQuestionDALFacadeTest {

    private static final String CHAPTER = "ch-1";

    private StubDAOFactory stubs;
    private IDALFacade dal;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
    }

    private static VocabularyMatchingQuestionDTO question(String id, int order, String prompt) {
        return new VocabularyMatchingQuestionDTO(id, CHAPTER, order, prompt, Arrays.asList(
                new MatchingPairDTO(id + "-p1", "سلام", "Hello"),
                new MatchingPairDTO(id + "-p2", "خداحافظ", "Goodbye")));
    }

    @Test
    void mySQLFactory_createsTheMySQLVocabularyMatchingDAO() {
        assertTrue(new MySQLDAOFactory().createVocabularyMatchingQuestionDAO()
                instanceof MySQLVocabularyMatchingQuestionDAO);
    }

    @Test
    void add_isPassedToTheVocabularyMatchingDAO() throws DALException {
        dal.addVocabularyMatchingQuestion(question("q1", 1, "جوڑیاں ملائیں"));

        assertTrue(stubs.questionDAO.rows.get("q1") instanceof VocabularyMatchingQuestionDTO);
    }

    @Test
    void getById_returnsTheQuestionWithItsPairs() throws DALException {
        dal.addVocabularyMatchingQuestion(question("q1", 1, "جوڑیاں ملائیں"));

        VocabularyMatchingQuestionDTO loaded = dal.getVocabularyMatchingQuestionById("q1");

        assertEquals("جوڑیاں ملائیں", loaded.getPrompt());
        assertEquals(2, loaded.getPairs().size());
        assertEquals("سلام", loaded.getPairs().get(0).getLeftItem());
        assertEquals("Hello", loaded.getPairs().get(0).getRightItem());
    }

    @Test
    void getByChapter_returnsTheQuestionsInTheirOrder() throws DALException {
        dal.addVocabularyMatchingQuestion(question("q2", 2, "second"));
        dal.addVocabularyMatchingQuestion(question("q1", 1, "first"));

        List<VocabularyMatchingQuestionDTO> loaded = dal.getVocabularyMatchingQuestionsByChapter(CHAPTER);

        assertEquals(2, loaded.size());
        assertEquals("q1", loaded.get(0).getId());
        assertEquals("q2", loaded.get(1).getId());
    }

    @Test
    void update_isPassedToTheDAO() throws DALException {
        dal.addVocabularyMatchingQuestion(question("q1", 1, "old"));

        assertTrue(dal.updateVocabularyMatchingQuestion(question("q1", 1, "new")));
        assertEquals("new", stubs.questionDAO.rows.get("q1").getPrompt());
    }

    @Test
    void delete_isPassedToTheDAO() throws DALException {
        dal.addVocabularyMatchingQuestion(question("q1", 1, "prompt"));

        assertTrue(dal.deleteVocabularyMatchingQuestion("q1"));
        assertNull(dal.getVocabularyMatchingQuestionById("q1"));
        assertFalse(dal.deleteVocabularyMatchingQuestion("q1"));
    }

    @Test
    void commonQuestionDAO_seesTheMatchingQuestionWithItsType() throws DALException {
        dal.addVocabularyMatchingQuestion(question("q1", 1, "prompt"));

        List<QuestionDTO> all = dal.getQuestionsByChapter(CHAPTER);

        assertEquals(1, all.size());
        assertEquals(ExerciseType.VOCABULARY_MATCHING, all.get(0).getExerciseType());
    }
}
