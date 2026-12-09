package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.AnswerOptionDTO;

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
 * UC-05 Multiple choice - MySQL DAO tests with a real database (Moiz Tariq, 24F-3042).
 * They use the separate test database persian_app_test and are skipped when MySQL is not running.
 * Every test makes its own chapter and deletes it afterwards.
 */
class MySQLMultipleChoiceQuestionDAOTest {

    private DatabaseConnection database;
    private ChapterDTO chapter;
    private MySQLMultipleChoiceQuestionDAO dao;

    @BeforeEach
    void setUp() throws DALException {
        database = MySQLTestDatabase.connectOrSkip();
        chapter = MySQLTestDatabase.addTestChapter(database);
        dao = new MySQLMultipleChoiceQuestionDAO(database);
    }

    @AfterEach
    void tearDown() throws DALException {
        MySQLTestDatabase.deleteTestChapter(database, chapter);
    }

    private MultipleChoiceQuestionDTO question(int order, String prompt, String... optionTexts) {
        List<AnswerOptionDTO> options = new ArrayList<AnswerOptionDTO>();
        for (int i = 0; i < optionTexts.length; i++) {
            options.add(new AnswerOptionDTO(newId(), optionTexts[i], i == 0));
        }
        return new MultipleChoiceQuestionDTO(newId(), chapter.getId(), order, prompt, options);
    }

    @Test
    void add_thenGetById_returnsTheSameQuestionAndOptions() throws DALException {
        MultipleChoiceQuestionDTO saved = question(1, "سلام یعنی چه؟", "Hello", "Goodbye", "Thanks");
        dao.addMultipleChoiceQuestion(saved);

        MultipleChoiceQuestionDTO loaded = dao.getMultipleChoiceQuestionById(saved.getId());

        assertEquals("سلام یعنی چه؟", loaded.getPrompt());          // Persian text kept exactly (utf8mb4)
        assertEquals(chapter.getId(), loaded.getChapterId());
        assertEquals(1, loaded.getDisplayOrder());
        assertEquals(Arrays.asList("Hello", "Goodbye", "Thanks"), texts(loaded));   // option order kept
        assertEquals("Hello", loaded.getCorrectOption().getText());
    }

    @Test
    void getByChapter_returnsTheQuestionsInDisplayOrder() throws DALException {
        MultipleChoiceQuestionDTO second = question(2, "second", "a", "b");
        MultipleChoiceQuestionDTO first = question(1, "first", "a", "b");
        dao.addMultipleChoiceQuestion(second);
        dao.addMultipleChoiceQuestion(first);

        List<MultipleChoiceQuestionDTO> loaded = dao.getMultipleChoiceQuestionsByChapter(chapter.getId());

        assertEquals(2, loaded.size());
        assertEquals(first.getId(), loaded.get(0).getId());
        assertEquals(second.getId(), loaded.get(1).getId());
    }

    @Test
    void update_changesThePromptAndReplacesTheOptions() throws DALException {
        MultipleChoiceQuestionDTO saved = question(1, "old", "a", "b");
        dao.addMultipleChoiceQuestion(saved);

        MultipleChoiceQuestionDTO changed = question(1, "new", "x", "y", "z");
        changed.setId(saved.getId());
        assertTrue(dao.updateMultipleChoiceQuestion(changed));

        MultipleChoiceQuestionDTO loaded = dao.getMultipleChoiceQuestionById(saved.getId());
        assertEquals("new", loaded.getPrompt());
        assertEquals(Arrays.asList("x", "y", "z"), texts(loaded));
    }

    @Test
    void update_unknownQuestion_returnsFalse() throws DALException {
        assertFalse(dao.updateMultipleChoiceQuestion(question(1, "nobody", "a", "b")));
    }

    @Test
    void getById_unknownQuestion_returnsNull() throws DALException {
        assertNull(dao.getMultipleChoiceQuestionById(newId()));
    }

    @Test
    void delete_removesTheQuestionAndItsOptions() throws Exception {
        MultipleChoiceQuestionDTO saved = question(1, "prompt", "a", "b");
        dao.addMultipleChoiceQuestion(saved);

        assertTrue(dao.deleteMultipleChoiceQuestion(saved.getId()));

        assertNull(dao.getMultipleChoiceQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_options", saved.getId()));
        assertFalse(dao.deleteMultipleChoiceQuestion(saved.getId()));
    }

    @Test
    void deletingTheChapter_deletesItsQuestionsAndOptions() throws Exception {
        MultipleChoiceQuestionDTO saved = question(1, "prompt", "a", "b");
        dao.addMultipleChoiceQuestion(saved);

        MySQLTestDatabase.deleteTestChapter(database, chapter);
        chapter = null;

        assertNull(dao.getMultipleChoiceQuestionById(saved.getId()));
        assertEquals(0, MySQLTestDatabase.countChildRows(database, "question_options", saved.getId()));
    }

    @Test
    void newOrder_isSavedByTheCommonQuestionDAO() throws DALException {
        MultipleChoiceQuestionDTO first = question(1, "first", "a", "b");
        MultipleChoiceQuestionDTO second = question(2, "second", "a", "b");
        dao.addMultipleChoiceQuestion(first);
        dao.addMultipleChoiceQuestion(second);

        first.setDisplayOrder(2);
        second.setDisplayOrder(1);
        new MySQLQuestionDAO(database).updateQuestionOrders(Arrays.<QuestionDTO>asList(first, second));

        List<MultipleChoiceQuestionDTO> loaded = dao.getMultipleChoiceQuestionsByChapter(chapter.getId());
        assertEquals(second.getId(), loaded.get(0).getId());
        assertEquals(first.getId(), loaded.get(1).getId());
    }

    private static List<String> texts(MultipleChoiceQuestionDTO question) {
        List<String> texts = new ArrayList<String>();
        for (AnswerOptionDTO option : question.getOptions()) {
            texts.add(option.getText());
        }
        return texts;
    }
}
