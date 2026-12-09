package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;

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
 * UC-09 Persian typing - MySQL DAO tests with a real database (Muhammad Ahmed, 24F-3080).
 * Persistence of prompts, model answers, alternatives and order (FR-PT-10, NFR-RL-01). They use the
 * separate test database persian_app_test and are skipped when MySQL is not running.
 */
class MySQLPersianTypingQuestionDAOTest {

    private DatabaseConnection database;
    private ChapterDTO chapter;
    private MySQLPersianTypingQuestionDAO dao;

    @BeforeEach
    void setUp() throws DALException {
        database = MySQLTestDatabase.connectOrSkip();
        chapter = MySQLTestDatabase.addTestChapter(database);
        dao = new MySQLPersianTypingQuestionDAO(database);
    }

    @AfterEach
    void tearDown() throws DALException {
        MySQLTestDatabase.deleteTestChapter(database, chapter);
    }

    private PersianTypingQuestionDTO question(int order, String prompt, String model, String... alternatives) {
        return new PersianTypingQuestionDTO(newId(), chapter.getId(), order, prompt, model, Arrays.asList(alternatives));
    }

    @Test
    void add_thenGetById_returnsTheModelAnswerAndAlternativesExactly() throws DALException {
        PersianTypingQuestionDTO saved = question(1, "«کتاب» لکھیں", "کتاب", "کتاب‌ها", "مِی‌خواهم");
        dao.addPersianTypingQuestion(saved);

        PersianTypingQuestionDTO loaded = dao.getPersianTypingQuestionById(saved.getId());

        assertEquals("«کتاب» لکھیں", loaded.getPrompt());
        assertEquals("کتاب", loaded.getModelAnswer());
        assertEquals(Arrays.asList("کتاب‌ها", "مِی‌خواهم"), loaded.getAlternativeAnswers());  // ZWNJ and zer kept
    }

    @Test
    void add_withoutAlternatives_savesOnlyTheModelAnswer() throws Exception {
        PersianTypingQuestionDTO saved = question(1, "prompt", "سلام");
        dao.addPersianTypingQuestion(saved);

        assertEquals(Collections.singletonList("سلام"), dao.getPersianTypingQuestionById(saved.getId()).getAcceptedAnswers());
        assertEquals(1, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
    }

    @Test
    void getByChapter_returnsTheQuestionsInDisplayOrder() throws DALException {
        PersianTypingQuestionDTO second = question(2, "second", "دو");
        PersianTypingQuestionDTO first = question(1, "first", "یک");
        dao.addPersianTypingQuestion(second);
        dao.addPersianTypingQuestion(first);

        List<PersianTypingQuestionDTO> loaded = dao.getPersianTypingQuestionsByChapter(chapter.getId());

        assertEquals(2, loaded.size());
        assertEquals(first.getId(), loaded.get(0).getId());
        assertEquals(second.getId(), loaded.get(1).getId());
    }

    @Test
    void update_changesThePromptAndReplacesTheAnswers() throws DALException {
        PersianTypingQuestionDTO saved = question(1, "old", "a", "b");
        dao.addPersianTypingQuestion(saved);

        PersianTypingQuestionDTO changed = question(1, "new", "x", "y", "z");
        changed.setId(saved.getId());
        assertTrue(dao.updatePersianTypingQuestion(changed));

        PersianTypingQuestionDTO loaded = dao.getPersianTypingQuestionById(saved.getId());
        assertEquals("new", loaded.getPrompt());
        assertEquals(Arrays.asList("x", "y", "z"), loaded.getAcceptedAnswers());
    }

    @Test
    void update_unknownQuestion_returnsFalse() throws DALException {
        assertFalse(dao.updatePersianTypingQuestion(question(1, "nobody", "a")));
    }

    @Test
    void getById_unknownQuestion_returnsNull() throws DALException {
        assertNull(dao.getPersianTypingQuestionById(newId()));
    }

    @Test
    void delete_removesTheQuestionAndItsAnswers() throws Exception {
        PersianTypingQuestionDTO saved = question(1, "prompt", "a", "b");
        dao.addPersianTypingQuestion(saved);

        assertTrue(dao.deletePersianTypingQuestion(saved.getId()));                            // BR-05

        assertNull(dao.getPersianTypingQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_answers", saved.getId()));
        assertFalse(dao.deletePersianTypingQuestion(saved.getId()));
    }

    @Test
    void newOrder_isSavedByTheCommonQuestionDAO() throws DALException {
        PersianTypingQuestionDTO first = question(1, "first", "a");
        PersianTypingQuestionDTO second = question(2, "second", "b");
        dao.addPersianTypingQuestion(first);
        dao.addPersianTypingQuestion(second);

        first.setDisplayOrder(2);
        second.setDisplayOrder(1);
        new MySQLQuestionDAO(database).updateQuestionOrders(Arrays.<QuestionDTO>asList(first, second));

        List<PersianTypingQuestionDTO> loaded = dao.getPersianTypingQuestionsByChapter(chapter.getId());
        assertEquals(second.getId(), loaded.get(0).getId());
        assertEquals(first.getId(), loaded.get(1).getId());
    }
}
