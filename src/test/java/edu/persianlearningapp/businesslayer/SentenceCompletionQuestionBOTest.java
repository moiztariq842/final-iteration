package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-07 Manage sentence-completion questions - unit tests (Haroon Noor, 24F-3084).
 * Covers the sentence-completion rules (SRS 13) and the common question rules for this type.
 */
class SentenceCompletionQuestionBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";
    private static final String PROMPT = "خالی جگہ پُر کریں";
    private static final String SENTENCE = "من ___ هستم.";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private SentenceCompletionQuestionBO completionBO;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        completionBO = new SentenceCompletionQuestionBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Introductions"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.SENTENCE_COMPLETION));
        dal.saveExerciseTypes(OTHER_CHAPTER, Arrays.asList(ExerciseType.SENTENCE_COMPLETION));
    }

    // =============== sentence-completion rules ===============

    @Test
    void addQuestion_valid_isSavedWithModelFirstAndAlternativesInOrder() throws Exception {
        SentenceCompletionQuestionDTO added = completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE,
                "دانشجو", Arrays.asList("معلم", "پزشک"));

        SentenceCompletionQuestionDTO saved = completionBO.getSentenceCompletionQuestion(added.getId());
        assertEquals(SENTENCE, saved.getSentence());
        assertEquals("دانشجو", saved.getModelCompletion());
        assertEquals(Arrays.asList("معلم", "پزشک"), saved.getAlternativeCompletions());
        assertEquals(Arrays.asList("دانشجو", "معلم", "پزشک"), saved.getAcceptedAnswers()); // BR-10
    }

    @Test
    void addQuestion_withoutAlternatives_isAllowed() throws Exception {
        SentenceCompletionQuestionDTO added = completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE, "دانشجو", null);

        assertTrue(completionBO.getSentenceCompletionQuestion(added.getId()).getAlternativeCompletions().isEmpty());
    }

    @Test
    void addQuestion_longerBlankMarker_isAccepted() throws Exception {
        completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, "او _____ است.", "خوب", null);

        assertEquals(1, completionBO.getSentenceCompletionQuestions(CHAPTER).size());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void addQuestion_blankSentence_isRejected(String sentence) {
        assertEquals("sentence", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, sentence, "x", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_missingBlankMarker_isRejected() {
        assertEquals("sentence", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, "من دانشجو هستم.",
                "دانشجو", null)));
        assertEquals("sentence", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, "من __ هستم.",
                "دانشجو", null)));
    }

    @Test
    void addQuestion_twoBlankMarkers_isRejected() {
        assertEquals("sentence", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, "___ و ___",
                "x", null)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void addQuestion_missingModelCompletion_isRejected(String model) {
        assertEquals("modelCompletion", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE, model,
                null)));
    }

    @Test
    void addQuestion_blankPrompt_isRejected() {
        assertEquals("prompt", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, " ", SENTENCE, "x", null)));
    }

    @Test
    void addQuestion_blankAlternative_isRejected() {
        assertEquals("alternatives", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE,
                "دانشجو", Arrays.asList("معلم", " "))));
    }

    @Test
    void addQuestion_duplicateAlternatives_areRejected() {
        assertEquals("alternatives", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE,
                "دانشجو", Arrays.asList("معلم", "معلم"))));
    }

    @Test
    void addQuestion_alternativeEqualToModel_isRejected() {
        assertEquals("alternatives", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, "Complete", "I am a ___.",
                "student", Arrays.asList("  Student "))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void updateQuestion_reorderedAlternatives_areSavedInTheNewOrder() throws Exception {
        SentenceCompletionQuestionDTO question = completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE, "دانشجو",
                Arrays.asList("معلم", "پزشک", "مهندس"));

        completionBO.updateSentenceCompletionQuestion(question.getId(), PROMPT, SENTENCE, "دانشجو",
                Arrays.asList("مهندس", "معلم"));

        assertEquals(Arrays.asList("مهندس", "معلم"),
                completionBO.getSentenceCompletionQuestion(question.getId()).getAlternativeCompletions());
    }

    @Test
    void updateQuestion_valid_changesSentenceAndModel() throws Exception {
        SentenceCompletionQuestionDTO question = completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE, "دانشجو", null);

        completionBO.updateSentenceCompletionQuestion(question.getId(), PROMPT, "ما ___ هستیم.", "دانشجویان",
                Collections.<String>emptyList());

        SentenceCompletionQuestionDTO saved = completionBO.getSentenceCompletionQuestion(question.getId());
        assertEquals("ما ___ هستیم.", saved.getSentence());
        assertEquals("دانشجویان", saved.getModelCompletion());
    }

    @Test
    void updateQuestion_invalid_keepsTheLastValidVersion() throws Exception {
        SentenceCompletionQuestionDTO question = completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE, "دانشجو",
                Arrays.asList("معلم"));

        assertThrows(BusinessException.class, () -> completionBO.updateSentenceCompletionQuestion(question.getId(), PROMPT,
                "no blank here", "دانشجو", null));

        SentenceCompletionQuestionDTO saved = completionBO.getSentenceCompletionQuestion(question.getId());
        assertEquals(SENTENCE, saved.getSentence());
        assertEquals(Arrays.asList("معلم"), saved.getAlternativeCompletions());
    }

    // =============== common question rules (SRS 13) for this type ===============

    @Test
    void addQuestion_missingChapter_isRejectedAndNothingSaved() {
        assertEquals("chapter", fieldOf(() -> completionBO.addSentenceCompletionQuestion("missing", PROMPT, SENTENCE, "x", null)));
        assertEquals("chapter", fieldOf(() -> completionBO.addSentenceCompletionQuestion(" ", PROMPT, SENTENCE, "x", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_typeNotSelectedForTheChapter_isRejected() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.MULTIPLE_CHOICE));

        assertEquals("exerciseType", fieldOf(() -> completionBO.addSentenceCompletionQuestion(CHAPTER, PROMPT, SENTENCE, "x", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void questions_belongToTheirOwnChapterAndType() throws Exception {
        addValid(CHAPTER, "mine");
        addValid(OTHER_CHAPTER, "other chapter");
        putQuestionOfAnotherType("t1", CHAPTER, 50);

        List<SentenceCompletionQuestionDTO> questions = completionBO.getSentenceCompletionQuestions(CHAPTER);

        assertEquals(1, questions.size());
        assertEquals(CHAPTER, questions.get(0).getChapterId());
        assertEquals(ExerciseType.SENTENCE_COMPLETION, questions.get(0).getExerciseType());
    }

    @Test
    void getQuestion_unknownId_isRejected() {
        assertEquals("question", fieldOf(() -> completionBO.getSentenceCompletionQuestion("missing")));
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
        QuestionDTO a = addValid(CHAPTER, "a");
        putQuestionOfAnotherType("t1", CHAPTER, 2);
        QuestionDTO b = addValid(CHAPTER, "b");
        QuestionDTO c = addValid(CHAPTER, "c");

        completionBO.reorderQuestions(CHAPTER, Arrays.asList(c.getId(), a.getId(), b.getId()));

        assertEquals(Arrays.asList("c", "a", "b"), prompts(completionBO.getSentenceCompletionQuestions(CHAPTER)));
        assertEquals(2, stubs.questionDAO.rows.get("t1").getDisplayOrder());
        assertPositionsUnique();
    }

    @Test
    void reorderQuestions_invalidList_isRejectedAndOrderUnchanged() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        assertEquals("order", fieldOf(() -> completionBO.reorderQuestions(CHAPTER, null)));
        assertEquals("order", fieldOf(() -> completionBO.reorderQuestions(CHAPTER,
                Arrays.asList(a.getId(), a.getId()))));
        assertEquals("order", fieldOf(() -> completionBO.reorderQuestions(CHAPTER,
                Arrays.asList(b.getId(), "unknown"))));

        assertEquals(Arrays.asList("a", "b"), prompts(completionBO.getSentenceCompletionQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_upAndDown_changesTheSavedOrder() throws Exception {
        addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        completionBO.moveQuestion(CHAPTER, b.getId(), true);
        assertEquals(Arrays.asList("b", "a"), prompts(completionBO.getSentenceCompletionQuestions(CHAPTER)));

        completionBO.moveQuestion(CHAPTER, b.getId(), false);
        assertEquals(Arrays.asList("a", "b"), prompts(completionBO.getSentenceCompletionQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_firstUpOrLastDown_changesNothing() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        completionBO.moveQuestion(CHAPTER, a.getId(), true);
        completionBO.moveQuestion(CHAPTER, b.getId(), false);

        assertEquals(Arrays.asList("a", "b"), prompts(completionBO.getSentenceCompletionQuestions(CHAPTER)));
    }

    @Test
    void deleteQuestion_cancelled_keepsTheQuestionAndItsAnswers() throws Exception {
        SentenceCompletionQuestionDTO question = addValid(CHAPTER, "keep me");

        assertFalse(completionBO.deleteSentenceCompletionQuestion(question.getId(), false));

        assertEquals(2, completionBO.getSentenceCompletionQuestion(question.getId()).getAcceptedAnswers().size());
    }

    @Test
    void deleteQuestion_confirmed_removesTheQuestionWithAllItsAcceptedAnswers() throws Exception {
        SentenceCompletionQuestionDTO question = addValid(CHAPTER, "delete me");
        addValid(CHAPTER, "stays");

        assertTrue(completionBO.deleteSentenceCompletionQuestion(question.getId(), true));

        assertFalse(stubs.questionDAO.rows.containsKey(question.getId()));
        assertThrows(BusinessException.class, () -> completionBO.getSentenceCompletionQuestion(question.getId()));
        assertEquals(1, completionBO.getSentenceCompletionQuestions(CHAPTER).size());
    }

    @Test
    void deleteQuestion_unknownQuestion_isRejected() {
        assertThrows(BusinessException.class, () -> completionBO.deleteSentenceCompletionQuestion("missing", true));
    }

    @Test
    void questionOperations_doNotChangeInstructionalContentOrGlossary() throws Exception {
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "دانشجو", "طالب علم"));
        dal.saveStructure(CHAPTER, Arrays.asList(new ChapterComponentDTO("c1", CHAPTER, ComponentType.EXAMPLES, 1)));
        dal.saveContent(new ComponentContentDTO("c1", "مثال"));

        SentenceCompletionQuestionDTO question = addValid(CHAPTER, "q");
        completionBO.updateSentenceCompletionQuestion(question.getId(), "q2", SENTENCE, "معلم", null);
        completionBO.deleteSentenceCompletionQuestion(question.getId(), true);

        assertEquals("طالب علم", dal.getGlossaryEntryById("g1").getUrduMeaning());
        assertEquals("مثال", dal.getContent("c1").getText());
    }

    @Test
    void facade_forwardsSentenceCompletionOperationsToTheBO() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);

        SentenceCompletionQuestionDTO added = facade.addSentenceCompletionQuestion(CHAPTER, "p", SENTENCE, "دانشجو",
                null);
        facade.addSentenceCompletionQuestion(CHAPTER, "p2", SENTENCE, "معلم", null);
        facade.moveSentenceCompletionQuestion(CHAPTER, added.getId(), false);

        assertEquals(Arrays.asList("p2", "p"), prompts(facade.getSentenceCompletionQuestions(CHAPTER)));
        assertTrue(facade.deleteSentenceCompletionQuestion(added.getId(), true));
        assertEquals(1, facade.getSentenceCompletionQuestions(CHAPTER).size());
    }

    @Test
    void facade_tellsObserversWhenSentenceCompletionQuestionsChange() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        facade.addObserver(new Observer() {
            @Override
            public void update(LearningEventSource source) {
                events.add(source.getLastEvent());   // OBSERVER: pull the event from the subject
            }
        });

        SentenceCompletionQuestionDTO added = facade.addSentenceCompletionQuestion(CHAPTER, "p", SENTENCE, "دانشجو", null);
        facade.deleteSentenceCompletionQuestion(added.getId(), false);   // cancelled: nothing changes, so no event

        assertEquals(1, events.size());
        assertEquals(LearningEvent.Kind.QUESTIONS_CHANGED, events.get(0).getKind());
        assertEquals(ExerciseType.SENTENCE_COMPLETION, events.get(0).getExerciseType());
        assertEquals(CHAPTER, events.get(0).getChapterId());
    }

    // =============== helpers ===============

    private SentenceCompletionQuestionDTO addValid(String chapterId, String prompt) throws BusinessException {
        return completionBO.addSentenceCompletionQuestion(chapterId, prompt, SENTENCE, "دانشجو", Arrays.asList("معلم"));
    }

    /** A question of another exercise type in the same chapter (only its common data is needed). */
    private void putQuestionOfAnotherType(String id, String chapterId, int position) {
        stubs.questionDAO.rows.put(id, new QuestionDTO(id, chapterId, ExerciseType.TRANSLATION, position, "other type"));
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
