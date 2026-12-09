package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static edu.persianlearningapp.dataaccesslayer.MySQLTestDatabase.newId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-06 Vocabulary matching - MySQL DAO tests with a real database (Wabil Rehman, 24F-3117).
 * They use the separate test database persian_app_test and are skipped when MySQL is not running.
 * Every test makes its own chapter and deletes it afterwards.
 */
class MySQLVocabularyMatchingQuestionDAOTest {

    private DatabaseConnection database;
    private ChapterDTO chapter;
    private MySQLVocabularyMatchingQuestionDAO dao;

    @BeforeEach
    void setUp() throws DALException {
        database = MySQLTestDatabase.connectOrSkip();
        chapter = MySQLTestDatabase.addTestChapter(database);
        dao = new MySQLVocabularyMatchingQuestionDAO(database);
    }

    @AfterEach
    void tearDown() throws DALException {
        MySQLTestDatabase.deleteTestChapter(database, chapter);
    }

    /** @param items left, right, left, right, ... */
    private VocabularyMatchingQuestionDTO question(int order, String prompt, String... items) {
        List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();
        for (int i = 0; i < items.length; i += 2) {
            pairs.add(new MatchingPairDTO(newId(), items[i], items[i + 1]));
        }
        return new VocabularyMatchingQuestionDTO(newId(), chapter.getId(), order, prompt, pairs);
    }

    @Test
    void add_thenGetById_returnsTheSameQuestionAndPairs() throws DALException {
        VocabularyMatchingQuestionDTO saved = question(1, "جوڑیاں ملائیں", "سلام", "Hello", "کتاب", "Book");
        dao.addVocabularyMatchingQuestion(saved);

        VocabularyMatchingQuestionDTO loaded = dao.getVocabularyMatchingQuestionById(saved.getId());

        assertEquals("جوڑیاں ملائیں", loaded.getPrompt());            // Urdu text kept exactly (utf8mb4)
        assertEquals(chapter.getId(), loaded.getChapterId());
        assertEquals(Arrays.asList("سلام=Hello", "کتاب=Book"), texts(loaded));   // pair order kept
    }

    @Test
    void getByChapter_returnsTheQuestionsInDisplayOrder() throws DALException {
        VocabularyMatchingQuestionDTO second = question(2, "second", "a", "1", "b", "2");
        VocabularyMatchingQuestionDTO first = question(1, "first", "a", "1", "b", "2");
        dao.addVocabularyMatchingQuestion(second);
        dao.addVocabularyMatchingQuestion(first);

        List<VocabularyMatchingQuestionDTO> loaded = dao.getVocabularyMatchingQuestionsByChapter(chapter.getId());

        assertEquals(2, loaded.size());
        assertEquals(first.getId(), loaded.get(0).getId());
        assertEquals(second.getId(), loaded.get(1).getId());
    }

    @Test
    void update_changesThePromptAndReplacesThePairs() throws DALException {
        VocabularyMatchingQuestionDTO saved = question(1, "old", "a", "1", "b", "2");
        dao.addVocabularyMatchingQuestion(saved);

        VocabularyMatchingQuestionDTO changed = question(1, "new", "x", "7", "y", "8", "z", "9");
        changed.setId(saved.getId());
        assertTrue(dao.updateVocabularyMatchingQuestion(changed));

        VocabularyMatchingQuestionDTO loaded = dao.getVocabularyMatchingQuestionById(saved.getId());
        assertEquals("new", loaded.getPrompt());
        assertEquals(Arrays.asList("x=7", "y=8", "z=9"), texts(loaded));
    }

    @Test
    void update_unknownQuestion_returnsFalse() throws DALException {
        assertFalse(dao.updateVocabularyMatchingQuestion(question(1, "nobody", "a", "1", "b", "2")));
    }

    @Test
    void getById_unknownQuestion_returnsNull() throws DALException {
        assertNull(dao.getVocabularyMatchingQuestionById(newId()));
    }

    @Test
    void delete_removesTheQuestionAndItsPairs() throws Exception {
        VocabularyMatchingQuestionDTO saved = question(1, "prompt", "a", "1", "b", "2");
        dao.addVocabularyMatchingQuestion(saved);

        assertTrue(dao.deleteVocabularyMatchingQuestion(saved.getId()));

        assertNull(dao.getVocabularyMatchingQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_pairs", saved.getId()));
        assertFalse(dao.deleteVocabularyMatchingQuestion(saved.getId()));
    }

    @Test
    void deletingTheChapter_deletesItsQuestionsAndPairs() throws Exception {
        VocabularyMatchingQuestionDTO saved = question(1, "prompt", "a", "1", "b", "2");
        dao.addVocabularyMatchingQuestion(saved);

        MySQLTestDatabase.deleteTestChapter(database, chapter);
        chapter = null;

        assertNull(dao.getVocabularyMatchingQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_pairs", saved.getId()));
    }

    @Test
    void newOrder_isSavedByTheCommonQuestionDAO() throws DALException {
        VocabularyMatchingQuestionDTO first = question(1, "first", "a", "1", "b", "2");
        VocabularyMatchingQuestionDTO second = question(2, "second", "a", "1", "b", "2");
        dao.addVocabularyMatchingQuestion(first);
        dao.addVocabularyMatchingQuestion(second);

        first.setDisplayOrder(2);
        second.setDisplayOrder(1);
        new MySQLQuestionDAO(database).updateQuestionOrders(Arrays.<QuestionDTO>asList(first, second));

        List<VocabularyMatchingQuestionDTO> loaded = dao.getVocabularyMatchingQuestionsByChapter(chapter.getId());
        assertEquals(second.getId(), loaded.get(0).getId());
        assertEquals(first.getId(), loaded.get(1).getId());
    }

    private static List<String> texts(VocabularyMatchingQuestionDTO question) {
        List<String> texts = new ArrayList<String>();
        for (MatchingPairDTO pair : question.getPairs()) {
            texts.add(pair.getLeftItem() + "=" + pair.getRightItem());
        }
        return texts;
    }
}
