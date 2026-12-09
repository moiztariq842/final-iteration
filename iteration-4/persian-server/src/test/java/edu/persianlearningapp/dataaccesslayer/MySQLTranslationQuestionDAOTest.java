package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static edu.persianlearningapp.dataaccesslayer.MySQLTestDatabase.newId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-08 Translation - MySQL DAO tests with a real database (Muhammad Ahmed, 24F-3080).
 * They use the separate test database persian_app_test and are skipped when MySQL is not running.
 * Every test makes its own chapter and deletes it afterwards.
 */
class MySQLTranslationQuestionDAOTest {

    private DatabaseConnection database;
    private ChapterDTO chapter;
    private MySQLTranslationQuestionDAO dao;

    @BeforeEach
    void setUp() throws DALException {
        database = MySQLTestDatabase.connectOrSkip();
        chapter = MySQLTestDatabase.addTestChapter(database);
        dao = new MySQLTranslationQuestionDAO(database);
    }

    @AfterEach
    void tearDown() throws DALException {
        MySQLTestDatabase.deleteTestChapter(database, chapter);
    }

    private TranslationQuestionDTO question(int order, String prompt, String source, String model,
                                         String... alternatives) {
        return new TranslationQuestionDTO(newId(), chapter.getId(), order, prompt, source, model,
                Arrays.asList(alternatives));
    }

    @Test
    void add_thenGetById_returnsTheSourceTextAndTranslations() throws DALException {
        TranslationQuestionDTO saved = question(1, "اردو میں ترجمہ کریں", "صبح بخیر", "صبح بخیر", "شب بخیر نہیں", "آداب");
        dao.addTranslationQuestion(saved);

        TranslationQuestionDTO loaded = dao.getTranslationQuestionById(saved.getId());

        assertEquals("اردو میں ترجمہ کریں", loaded.getPrompt());
        assertEquals("صبح بخیر", loaded.getSourceText());              // Persian text kept exactly (utf8mb4)
        assertEquals("صبح بخیر", loaded.getModelTranslation());
        assertEquals(Arrays.asList("شب بخیر نہیں", "آداب"), loaded.getAlternativeTranslations());   // order kept
    }

    @Test
    void add_withoutAlternatives_savesOnlyTheModelTranslation() throws Exception {
        TranslationQuestionDTO saved = question(1, "prompt", "سلام", "السلام علیکم");
        dao.addTranslationQuestion(saved);

        TranslationQuestionDTO loaded = dao.getTranslationQuestionById(saved.getId());

        assertEquals(Collections.singletonList("السلام علیکم"), loaded.getAcceptedAnswers());
        assertEquals(1, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
    }

    @Test
    void getByChapter_returnsTheQuestionsInDisplayOrder() throws DALException {
        TranslationQuestionDTO second = question(2, "second", "a", "b");
        TranslationQuestionDTO first = question(1, "first", "a", "b");
        dao.addTranslationQuestion(second);
        dao.addTranslationQuestion(first);

        List<TranslationQuestionDTO> loaded = dao.getTranslationQuestionsByChapter(chapter.getId());

        assertEquals(2, loaded.size());
        assertEquals(first.getId(), loaded.get(0).getId());
        assertEquals(second.getId(), loaded.get(1).getId());
    }

    @Test
    void update_changesTheSourceTextAndReplacesTheTranslations() throws DALException {
        TranslationQuestionDTO saved = question(1, "old", "old text", "a", "b");
        dao.addTranslationQuestion(saved);

        TranslationQuestionDTO changed = question(1, "new", "new text", "x", "y", "z");
        changed.setId(saved.getId());
        assertTrue(dao.updateTranslationQuestion(changed));

        TranslationQuestionDTO loaded = dao.getTranslationQuestionById(saved.getId());
        assertEquals("new", loaded.getPrompt());
        assertEquals("new text", loaded.getSourceText());
        assertEquals(Arrays.asList("x", "y", "z"), loaded.getAcceptedAnswers());
    }

    @Test
    void update_unknownQuestion_returnsFalse() throws DALException {
        assertFalse(dao.updateTranslationQuestion(question(1, "nobody", "a", "b")));
    }

    @Test
    void getById_unknownQuestion_returnsNull() throws DALException {
        assertNull(dao.getTranslationQuestionById(newId()));
    }

    @Test
    void delete_removesTheQuestionAndItsTranslations() throws Exception {
        TranslationQuestionDTO saved = question(1, "prompt", "a", "b", "c");
        dao.addTranslationQuestion(saved);

        assertTrue(dao.deleteTranslationQuestion(saved.getId()));

        assertNull(dao.getTranslationQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
        assertFalse(dao.deleteTranslationQuestion(saved.getId()));
    }

    @Test
    void deletingTheChapter_deletesItsQuestionsAndTranslations() throws Exception {
        TranslationQuestionDTO saved = question(1, "prompt", "a", "b", "c");
        dao.addTranslationQuestion(saved);

        MySQLTestDatabase.deleteTestChapter(database, chapter);
        chapter = null;

        assertNull(dao.getTranslationQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
    }

    @Test
    void newOrder_isSavedByTheCommonQuestionDAO() throws DALException {
        TranslationQuestionDTO first = question(1, "first", "a", "b");
        TranslationQuestionDTO second = question(2, "second", "a", "b");
        dao.addTranslationQuestion(first);
        dao.addTranslationQuestion(second);

        first.setDisplayOrder(2);
        second.setDisplayOrder(1);
        new MySQLQuestionDAO(database).updateQuestionOrders(Arrays.<QuestionDTO>asList(first, second));

        List<TranslationQuestionDTO> loaded = dao.getTranslationQuestionsByChapter(chapter.getId());
        assertEquals(second.getId(), loaded.get(0).getId());
        assertEquals(first.getId(), loaded.get(1).getId());
    }
}
