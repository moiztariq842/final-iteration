package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the configuration-based Abstract Factory and the DAL facade wiring.
 * No database connection is opened: creating MySQLDAOFactory does not connect.
 */
class AbstractDAOFactoryTest {

    @Test
    void getInstance_createsTheFactoryNamedInConfigProperties() {
        assertTrue(AbstractDAOFactory.getInstance() instanceof MySQLDAOFactory);
    }

    @Test
    void getInstance_alwaysReturnsTheSameFactory() {
        assertSame(AbstractDAOFactory.getInstance(), AbstractDAOFactory.getInstance());
    }

    @Test
    void dalFacade_rejectsAMissingDAO() {
        StubDAOFactory stubs = new StubDAOFactory();
        assertThrows(IllegalArgumentException.class, () -> new DALFacade(
                null, stubs.createComponentDAO(), stubs.createComponentContentDAO(), stubs.createGlossaryDAO(),
                // UC-05 (Moiz Tariq)
                stubs.createMultipleChoiceQuestionDAO(),
                // UC-06 (Wabil Rehman)
                stubs.createVocabularyMatchingQuestionDAO(),
                // UC-07 (Haroon Noor)
                stubs.createSentenceCompletionQuestionDAO(),
                // UC-08 (Muhammad Ahmed)
                stubs.createTranslationQuestionDAO(),
                // UC-09 (Muhammad Ahmed)
                stubs.createPersianTypingQuestionDAO(),
                // Iteration 2 common
                stubs.createExerciseConfigurationDAO(), null));
    }

    @Test
    void dalFacade_delegatesToTheGivenDAOs() throws Exception {
        StubDAOFactory stubs = new StubDAOFactory();
        IDALFacade dal = stubs.createDALFacade();

        dal.addChapter(new ChapterDTO("c1", "Title"));

        assertTrue(stubs.chapterDAO.rows.containsKey("c1"));
    }
}
