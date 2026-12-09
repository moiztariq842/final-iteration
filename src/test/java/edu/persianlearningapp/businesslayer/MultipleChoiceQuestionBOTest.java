package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-05 Manage multiple-choice questions - unit tests (Moiz Tariq, 24F-3042).
 * Covers the multiple-choice rules (SRS 13) and the common question rules for this type.
 */
class MultipleChoiceQuestionBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private MultipleChoiceQuestionBO multipleChoiceBO;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        multipleChoiceBO = new MultipleChoiceQuestionBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Greetings"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.MULTIPLE_CHOICE));
        dal.saveExerciseTypes(OTHER_CHAPTER, Arrays.asList(ExerciseType.MULTIPLE_CHOICE));
    }

    // =============== multiple-choice rules ===============

    @Test
    void addQuestion_valid_isSavedWithOptionsInOrderAndOneCorrect() throws Exception {
        MultipleChoiceQuestionDTO added = multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "«سلام» یعنی چه؟",
                options(1, "Goodbye", "Hello", "Thanks"));

        MultipleChoiceQuestionDTO saved = multipleChoiceBO.getMultipleChoiceQuestion(added.getId());
        assertEquals("«سلام» یعنی چه؟", saved.getPrompt());
        assertEquals(Arrays.asList("Goodbye", "Hello", "Thanks"), texts(saved.getOptions()));
        assertEquals("Hello", saved.getCorrectOption().getText());
        for (AnswerOptionDTO option : saved.getOptions()) {
            assertNotNull(option.getId());
        }
    }

    @Test
    void addQuestion_optionTextsAreTrimmedAndPersianIsKept() throws Exception {
        MultipleChoiceQuestionDTO added = multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "  کدام درست است؟  ",
                options(0, "  می‌خواهم ", "میخواهم"));

        assertEquals("کدام درست است؟", added.getPrompt());
        assertEquals("می‌خواهم", added.getOptions().get(0).getText()); // zero-width non-joiner kept
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void addQuestion_blankPrompt_isRejectedAndNothingSaved(String prompt) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, prompt, options(0, "a", "b")));

        assertEquals("prompt", e.getField());
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_fewerThanTwoOptions_isRejected() {
        assertEquals("options", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p", null)));
        assertEquals("options", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p",
                Collections.<AnswerOptionDTO>emptyList())));
        assertEquals("options", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p", options(0, "only one"))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void addQuestion_blankOption_isRejected(String blank) {
        List<AnswerOptionDTO> options = new ArrayList<AnswerOptionDTO>(options(0, "a", "b"));
        options.add(new AnswerOptionDTO(null, blank, false));

        assertEquals("options", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p", options)));
    }

    @Test
    void addQuestion_duplicateOptions_ignoringSpacesAndCase_isRejected() {
        assertEquals("options", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p",
                options(0, "Salam", "  salam "))));
        assertEquals("options", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p",
                options(0, "سلام", "خداحافظ", "سلام"))));
    }

    @Test
    void addQuestion_noCorrectOption_isRejected() {
        List<AnswerOptionDTO> noneCorrect = Arrays.asList(
                new AnswerOptionDTO(null, "a", false), new AnswerOptionDTO(null, "b", false));

        assertEquals("correctOption", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p", noneCorrect)));
    }

    @Test
    void addQuestion_moreThanOneCorrectOption_isRejected() {
        List<AnswerOptionDTO> twoCorrect = Arrays.asList(new AnswerOptionDTO(null, "a", true),
                new AnswerOptionDTO(null, "b", true), new AnswerOptionDTO(null, "c", false));

        assertEquals("correctOption", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p", twoCorrect)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void updateQuestion_valid_changesPromptAndOptionsAndKeepsPosition() throws Exception {
        MultipleChoiceQuestionDTO question = multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "old", options(0, "a", "b"));

        multipleChoiceBO.updateMultipleChoiceQuestion(question.getId(), "new", options(2, "x", "y", "z"));

        MultipleChoiceQuestionDTO saved = multipleChoiceBO.getMultipleChoiceQuestion(question.getId());
        assertEquals("new", saved.getPrompt());
        assertEquals(Arrays.asList("x", "y", "z"), texts(saved.getOptions()));
        assertEquals("z", saved.getCorrectOption().getText());
        assertEquals(question.getDisplayOrder(), saved.getDisplayOrder());
    }

    @Test
    void updateQuestion_reorderingAndEditingOptions_keepsTheCorrectSelection() throws Exception {
        MultipleChoiceQuestionDTO question = multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p",
                options(0, "Hello", "Bye", "Thanks"));
        List<AnswerOptionDTO> saved = multipleChoiceBO.getMultipleChoiceQuestion(question.getId()).getOptions();
        AnswerOptionDTO hello = saved.get(0);
        AnswerOptionDTO bye = saved.get(1);
        AnswerOptionDTO thanks = saved.get(2);

        // move "Hello" to the end and change the text of another option
        multipleChoiceBO.updateMultipleChoiceQuestion(question.getId(), "p", Arrays.asList(
                new AnswerOptionDTO(thanks.getId(), "Thank you", thanks.isCorrect()),
                new AnswerOptionDTO(bye.getId(), bye.getText(), bye.isCorrect()),
                new AnswerOptionDTO(hello.getId(), hello.getText(), hello.isCorrect())));

        AnswerOptionDTO correct = multipleChoiceBO.getMultipleChoiceQuestion(question.getId()).getCorrectOption();
        assertEquals(hello.getId(), correct.getId());
        assertEquals("Hello", correct.getText());
    }

    @Test
    void updateQuestion_invalid_keepsTheLastValidVersion() throws Exception {
        MultipleChoiceQuestionDTO question = multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "valid", options(1, "a", "b"));

        assertThrows(BusinessException.class,
                () -> multipleChoiceBO.updateMultipleChoiceQuestion(question.getId(), "changed", options(0, "only one")));
        assertThrows(BusinessException.class,
                () -> multipleChoiceBO.updateMultipleChoiceQuestion(question.getId(), " ", options(0, "x", "y")));

        MultipleChoiceQuestionDTO saved = multipleChoiceBO.getMultipleChoiceQuestion(question.getId());
        assertEquals("valid", saved.getPrompt());
        assertEquals(Arrays.asList("a", "b"), texts(saved.getOptions()));
        assertEquals("b", saved.getCorrectOption().getText());
    }

    @Test
    void updateQuestion_unknownQuestion_isRejected() {
        assertEquals("question", fieldOf(() -> multipleChoiceBO.updateMultipleChoiceQuestion("missing", "p", options(0, "a", "b"))));
    }

    // =============== common question rules (SRS 13) for this type ===============

    @Test
    void addQuestion_missingChapter_isRejectedAndNothingSaved() {
        assertEquals("chapter", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion("missing", "p", options(0, "a", "b"))));
        assertEquals("chapter", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(" ", "p", options(0, "a", "b"))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_typeNotSelectedForTheChapter_isRejected() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.TRANSLATION));

        assertEquals("exerciseType", fieldOf(() -> multipleChoiceBO.addMultipleChoiceQuestion(CHAPTER, "p", options(0, "a", "b"))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void questions_belongToTheirOwnChapterAndType() throws Exception {
        addValid(CHAPTER, "mine");
        addValid(OTHER_CHAPTER, "other chapter");
        putQuestionOfAnotherType("t1", CHAPTER, 50);

        List<MultipleChoiceQuestionDTO> questions = multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER);

        assertEquals(1, questions.size());
        assertEquals(CHAPTER, questions.get(0).getChapterId());
        assertEquals(ExerciseType.MULTIPLE_CHOICE, questions.get(0).getExerciseType());
    }

    @Test
    void getQuestion_unknownId_isRejected() {
        assertEquals("question", fieldOf(() -> multipleChoiceBO.getMultipleChoiceQuestion("missing")));
    }

    @Test
    void newQuestion_takesTheNextFreePosition_afterOtherTypes() throws Exception {
        putQuestionOfAnotherType("t1", CHAPTER, 1);

        QuestionDTO first = addValid(CHAPTER, "a");
        QuestionDTO second = addValid(CHAPTER, "b");

        assertEquals(2, first.getDisplayOrder());
        assertEquals(3, second.getDisplayOrder());
    }

    @Test
    void reorderQuestions_savesTheNewOrderAndKeepsOtherTypesInPlace() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");              // position 1
        putQuestionOfAnotherType("t1", CHAPTER, 2);       // another type at position 2
        QuestionDTO b = addValid(CHAPTER, "b");              // position 3
        QuestionDTO c = addValid(CHAPTER, "c");              // position 4

        multipleChoiceBO.reorderQuestions(CHAPTER, Arrays.asList(c.getId(), a.getId(), b.getId()));

        assertEquals(Arrays.asList("c", "a", "b"), prompts(multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER)));
        assertEquals(2, stubs.questionDAO.rows.get("t1").getDisplayOrder());
        assertPositionsUnique();
    }

    @Test
    void reorderQuestions_invalidList_isRejectedAndOrderUnchanged() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        assertEquals("order", fieldOf(() -> multipleChoiceBO.reorderQuestions(CHAPTER, null)));
        assertEquals("order", fieldOf(() -> multipleChoiceBO.reorderQuestions(CHAPTER, Arrays.asList(a.getId()))));
        assertEquals("order", fieldOf(() -> multipleChoiceBO.reorderQuestions(CHAPTER,
                Arrays.asList(a.getId(), a.getId()))));
        assertEquals("order", fieldOf(() -> multipleChoiceBO.reorderQuestions(CHAPTER,
                Arrays.asList(b.getId(), "unknown"))));

        assertEquals(Arrays.asList("a", "b"), prompts(multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_upAndDown_changesTheSavedOrder() throws Exception {
        addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");
        QuestionDTO c = addValid(CHAPTER, "c");

        multipleChoiceBO.moveQuestion(CHAPTER, c.getId(), true);
        assertEquals(Arrays.asList("a", "c", "b"), prompts(multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER)));

        multipleChoiceBO.moveQuestion(CHAPTER, b.getId(), true);
        multipleChoiceBO.moveQuestion(CHAPTER, b.getId(), true);
        assertEquals(Arrays.asList("b", "a", "c"), prompts(multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_firstUpOrLastDown_changesNothing() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        multipleChoiceBO.moveQuestion(CHAPTER, a.getId(), true);
        multipleChoiceBO.moveQuestion(CHAPTER, b.getId(), false);

        assertEquals(Arrays.asList("a", "b"), prompts(multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_unknownQuestion_isRejected() {
        assertEquals("question", fieldOf(() -> multipleChoiceBO.moveQuestion(CHAPTER, "missing", true)));
    }

    @Test
    void deleteQuestion_cancelled_keepsTheQuestionAndItsOptions() throws Exception {
        MultipleChoiceQuestionDTO question = addValid(CHAPTER, "keep me");

        assertFalse(multipleChoiceBO.deleteMultipleChoiceQuestion(question.getId(), false));

        assertEquals(2, multipleChoiceBO.getMultipleChoiceQuestion(question.getId()).getOptions().size());
    }

    @Test
    void deleteQuestion_confirmed_removesTheQuestionWithAllItsOptions() throws Exception {
        MultipleChoiceQuestionDTO question = addValid(CHAPTER, "delete me");
        addValid(CHAPTER, "stays");

        assertTrue(multipleChoiceBO.deleteMultipleChoiceQuestion(question.getId(), true));

        assertFalse(stubs.questionDAO.rows.containsKey(question.getId()));
        assertThrows(BusinessException.class, () -> multipleChoiceBO.getMultipleChoiceQuestion(question.getId()));
        assertEquals(1, multipleChoiceBO.getMultipleChoiceQuestions(CHAPTER).size());
    }

    @Test
    void deleteQuestion_unknownQuestion_isRejected() {
        assertThrows(BusinessException.class, () -> multipleChoiceBO.deleteMultipleChoiceQuestion("missing", true));
    }

    @Test
    void questionOperations_doNotChangeInstructionalContentOrGlossary() throws Exception {
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "سلام", "سلام / آداب"));
        dal.saveStructure(CHAPTER, Arrays.asList(new ChapterComponentDTO("c1", CHAPTER, ComponentType.EXAMPLES, 1)));
        dal.saveContent(new ComponentContentDTO("c1", "مثال: سلام!"));

        MultipleChoiceQuestionDTO question = addValid(CHAPTER, "q");
        multipleChoiceBO.updateMultipleChoiceQuestion(question.getId(), "q2", options(0, "x", "y"));
        multipleChoiceBO.deleteMultipleChoiceQuestion(question.getId(), true);

        assertEquals("سلام / آداب", dal.getGlossaryEntryById("g1").getUrduMeaning());
        assertEquals("مثال: سلام!", dal.getContent("c1").getText());
    }

    @Test
    void facade_forwardsMultipleChoiceOperationsToTheBO() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);

        MultipleChoiceQuestionDTO added = facade.addMultipleChoiceQuestion(CHAPTER, "p", options(0, "a", "b"));
        facade.addMultipleChoiceQuestion(CHAPTER, "p2", options(1, "c", "d"));
        facade.moveMultipleChoiceQuestion(CHAPTER, added.getId(), false);

        assertEquals(Arrays.asList("p2", "p"), prompts(facade.getMultipleChoiceQuestions(CHAPTER)));
        assertTrue(facade.deleteMultipleChoiceQuestion(added.getId(), true));
        assertEquals(1, facade.getMultipleChoiceQuestions(CHAPTER).size());
    }

    @Test
    void facade_tellsObserversWhenMultipleChoiceQuestionsChange() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        facade.addObserver(new Observer() {
            @Override
            public void update(LearningEventSource source) {
                events.add(source.getLastEvent());   // OBSERVER: pull the event from the subject
            }
        });

        MultipleChoiceQuestionDTO added = facade.addMultipleChoiceQuestion(CHAPTER, "p", options(0, "a", "b"));
        facade.deleteMultipleChoiceQuestion(added.getId(), false);   // cancelled: nothing changes, so no event

        assertEquals(1, events.size());
        assertEquals(LearningEvent.Kind.QUESTIONS_CHANGED, events.get(0).getKind());
        assertEquals(ExerciseType.MULTIPLE_CHOICE, events.get(0).getExerciseType());
        assertEquals(CHAPTER, events.get(0).getChapterId());
    }

    // =============== helpers ===============

    private MultipleChoiceQuestionDTO addValid(String chapterId, String prompt) throws BusinessException {
        return multipleChoiceBO.addMultipleChoiceQuestion(chapterId, prompt, options(0, "درست", "غلط"));
    }

    /** A question of another exercise type in the same chapter (only its common data is needed). */
    private void putQuestionOfAnotherType(String id, String chapterId, int position) {
        stubs.questionDAO.rows.put(id, new QuestionDTO(id, chapterId, ExerciseType.TRANSLATION, position, "other type"));
    }

    /** Options with the given texts; the option at correctIndex is marked correct. */
    private static List<AnswerOptionDTO> options(int correctIndex, String... texts) {
        List<AnswerOptionDTO> options = new ArrayList<AnswerOptionDTO>();
        for (int i = 0; i < texts.length; i++) {
            options.add(new AnswerOptionDTO(null, texts[i], i == correctIndex));
        }
        return options;
    }

    private static List<String> texts(List<AnswerOptionDTO> options) {
        List<String> texts = new ArrayList<String>();
        for (AnswerOptionDTO option : options) {
            texts.add(option.getText());
        }
        return texts;
    }

    private static List<String> prompts(List<? extends QuestionDTO> questions) {
        List<String> prompts = new ArrayList<String>();
        for (QuestionDTO question : questions) {
            prompts.add(question.getPrompt());
        }
        return prompts;
    }

    private void assertPositionsUnique() throws Exception {
        Set<Integer> positions = new HashSet<Integer>();
        for (QuestionDTO question : dal.getQuestionsByChapter(CHAPTER)) {
            assertTrue(positions.add(question.getDisplayOrder()), "position used twice: " + question.getDisplayOrder());
        }
    }

    private interface Action {
        void run() throws BusinessException;
    }

    private static String fieldOf(Action action) {
        return assertThrows(BusinessException.class, action::run).getField();
    }
}
