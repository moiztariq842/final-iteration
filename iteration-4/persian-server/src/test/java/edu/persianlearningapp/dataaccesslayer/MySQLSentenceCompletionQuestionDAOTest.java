package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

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
 * UC-07 Sentence completion - MySQL DAO tests with a real database (Haroon Noor, 24F-3084).
 * They use the separate test database persian_app_test and are skipped when MySQL is not running.
 * Every test makes its own chapter and deletes it afterwards.
 */
class MySQLSentenceCompletionQuestionDAOTest {

    private DatabaseConnection database;
    private ChapterDTO chapter;
    private MySQLSentenceCompletionQuestionDAO dao;

    @BeforeEach
    void setUp() throws DALException {
        database = MySQLTestDatabase.connectOrSkip();
        chapter = MySQLTestDatabase.addTestChapter(database);
        dao = new MySQLSentenceCompletionQuestionDAO(database);
    }

    @AfterEach
    void tearDown() throws DALException {
        MySQLTestDatabase.deleteTestChapter(database, chapter);
    }

    private SentenceCompletionQuestionDTO question(int order, String prompt, String sentence, String model,
                                                String... alternatives) {
        return new SentenceCompletionQuestionDTO(newId(), chapter.getId(), order, prompt, sentence, model,
                Arrays.asList(alternatives));
    }

    @Test
    void add_thenGetById_returnsTheSentenceAndAnswers() throws DALException {
        SentenceCompletionQuestionDTO saved = question(1, "خالی جگہ پُر کریں", "من ___ هستم.", "دانشجو", "معلم", "پزشک");
        dao.addSentenceCompletionQuestion(saved);

        SentenceCompletionQuestionDTO loaded = dao.getSentenceCompletionQuestionById(saved.getId());

        assertEquals("خالی جگہ پُر کریں", loaded.getPrompt());
        assertEquals("من ___ هستم.", loaded.getSentence());           // Persian text kept exactly (utf8mb4)
        assertEquals("دانشجو", loaded.getModelCompletion());
        assertEquals(Arrays.asList("معلم", "پزشک"), loaded.getAlternativeCompletions());   // order kept
    }

    @Test
    void add_withoutAlternatives_savesOnlyTheModelAnswer() throws Exception {
        SentenceCompletionQuestionDTO saved = question(1, "prompt", "او ___ است.", "خوب");
        dao.addSentenceCompletionQuestion(saved);

        SentenceCompletionQuestionDTO loaded = dao.getSentenceCompletionQuestionById(saved.getId());

        assertEquals(Collections.singletonList("خوب"), loaded.getAcceptedAnswers());
        assertEquals(1, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
    }

    @Test
    void getByChapter_returnsTheQuestionsInDisplayOrder() throws DALException {
        SentenceCompletionQuestionDTO second = question(2, "second", "a ___", "b");
        SentenceCompletionQuestionDTO first = question(1, "first", "a ___", "b");
        dao.addSentenceCompletionQuestion(second);
        dao.addSentenceCompletionQuestion(first);

        List<SentenceCompletionQuestionDTO> loaded = dao.getSentenceCompletionQuestionsByChapter(chapter.getId());

        assertEquals(2, loaded.size());
        assertEquals(first.getId(), loaded.get(0).getId());
        assertEquals(second.getId(), loaded.get(1).getId());
    }

    @Test
    void update_changesTheSentenceAndReplacesTheAnswers() throws DALException {
        SentenceCompletionQuestionDTO saved = question(1, "old", "old ___", "a", "b");
        dao.addSentenceCompletionQuestion(saved);

        SentenceCompletionQuestionDTO changed = question(1, "new", "new ___ text", "x", "y", "z");
        changed.setId(saved.getId());
        assertTrue(dao.updateSentenceCompletionQuestion(changed));

        SentenceCompletionQuestionDTO loaded = dao.getSentenceCompletionQuestionById(saved.getId());
        assertEquals("new", loaded.getPrompt());
        assertEquals("new ___ text", loaded.getSentence());
        assertEquals(Arrays.asList("x", "y", "z"), loaded.getAcceptedAnswers());
    }

    @Test
    void update_unknownQuestion_returnsFalse() throws DALException {
        assertFalse(dao.updateSentenceCompletionQuestion(question(1, "nobody", "a ___", "b")));
    }

    @Test
    void getById_unknownQuestion_returnsNull() throws DALException {
        assertNull(dao.getSentenceCompletionQuestionById(newId()));
    }

    @Test
    void delete_removesTheQuestionAndItsAnswers() throws Exception {
        SentenceCompletionQuestionDTO saved = question(1, "prompt", "a ___", "b", "c");
        dao.addSentenceCompletionQuestion(saved);

        assertTrue(dao.deleteSentenceCompletionQuestion(saved.getId()));

        assertNull(dao.getSentenceCompletionQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
        assertFalse(dao.deleteSentenceCompletionQuestion(saved.getId()));
    }

    @Test
    void deletingTheChapter_deletesItsQuestionsAndAnswers() throws Exception {
        SentenceCompletionQuestionDTO saved = question(1, "prompt", "a ___", "b", "c");
        dao.addSentenceCompletionQuestion(saved);

        MySQLTestDatabase.deleteTestChapter(database, chapter);
        chapter = null;

        assertNull(dao.getSentenceCompletionQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
    }

    @Test
    void newOrder_isSavedByTheCommonQuestionDAO() throws DALException {
        SentenceCompletionQuestionDTO first = question(1, "first", "a ___", "b");
        SentenceCompletionQuestionDTO second = question(2, "second", "a ___", "b");
        dao.addSentenceCompletionQuestion(first);
        dao.addSentenceCompletionQuestion(second);

        first.setDisplayOrder(2);
        second.setDisplayOrder(1);
        new MySQLQuestionDAO(database).updateQuestionOrders(Arrays.<QuestionDTO>asList(first, second));

        List<SentenceCompletionQuestionDTO> loaded = dao.getSentenceCompletionQuestionsByChapter(chapter.getId());
        assertEquals(second.getId(), loaded.get(0).getId());
        assertEquals(first.getId(), loaded.get(1).getId());
    }
}
