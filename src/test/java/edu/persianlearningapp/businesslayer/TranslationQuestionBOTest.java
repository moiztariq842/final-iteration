package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-08 Manage translation questions - unit tests (Muhammad Ahmed, 24F-3080).
 * Covers the translation rules (SRS 13) and the common question rules for this type.
 */
class TranslationQuestionBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";
    private static final String PROMPT = "اردو میں ترجمہ کریں";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private TranslationQuestionBO translationBO;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        translationBO = new TranslationQuestionBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Shopping"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.TRANSLATION));
        dal.saveExerciseTypes(OTHER_CHAPTER, Arrays.asList(ExerciseType.TRANSLATION));
    }

    // =============== translation rules ===============

    @Test
    void addQuestion_valid_isSavedWithModelFirstAndAlternativesInOrder() throws Exception {
        TranslationQuestionDTO added = translationBO.addTranslationQuestion(CHAPTER, PROMPT, "صبح بخیر",
                "صبح بخیر", Arrays.asList("صبح کا سلام"));

        TranslationQuestionDTO saved = translationBO.getTranslationQuestion(added.getId());
        assertEquals("صبح بخیر", saved.getSourceText());
        assertEquals("صبح بخیر", saved.getModelTranslation());
        assertEquals(Arrays.asList("صبح بخیر", "صبح کا سلام"), saved.getAcceptedAnswers()); // BR-10
    }

    @Test
    void persianAndUrduText_isPreservedWithoutCharacterLoss() throws Exception {
        String source = "می‌خواهم ۳ کتاب بخرم؛ «لطفاً» کمک کنید!";      // ZWNJ, Persian digit, punctuation
        String model = "میں تین کتابیں خریدنا چاہتا ہوں؛ «براہِ کرم» مدد کریں!"; // Urdu with zer
        String alternative = "مجھے ۳ کتابیں خریدنی ہیں۔";

        TranslationQuestionDTO added = translationBO.addTranslationQuestion(CHAPTER, PROMPT, source, model,
                Arrays.asList(alternative));

        TranslationQuestionDTO saved = translationBO.getTranslationQuestion(added.getId());
        assertEquals(source, saved.getSourceText());
        assertEquals(model, saved.getModelTranslation());
        assertEquals(alternative, saved.getAlternativeTranslations().get(0));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void addQuestion_missingSourceText_isRejected(String source) {
        assertEquals("sourceText", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, PROMPT, source, "x", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void addQuestion_missingModelTranslation_isRejected(String model) {
        assertEquals("modelTranslation", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, PROMPT, "سلام", model,
                null)));
    }

    @Test
    void addQuestion_blankPrompt_isRejected() {
        assertEquals("prompt", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, "", "سلام", "سلام", null)));
    }

    @Test
    void addQuestion_blankAlternative_isRejected() {
        assertEquals("alternatives", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, PROMPT, "سلام",
                "السلام علیکم", Arrays.asList("آداب", ""))));
    }

    @Test
    void addQuestion_duplicateAlternatives_areRejected() {
        assertEquals("alternatives", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, PROMPT, "سلام",
                "السلام علیکم", Arrays.asList("آداب", "  آداب "))));
    }

    @Test
    void addQuestion_alternativeEqualToModel_isRejected() {
        assertEquals("alternatives", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, PROMPT, "سلام",
                "السلام علیکم", Arrays.asList("السلام  علیکم"))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void updateQuestion_reorderedAlternatives_areSavedInTheNewOrder() throws Exception {
        TranslationQuestionDTO question = translationBO.addTranslationQuestion(CHAPTER, PROMPT, "خداحافظ", "خدا حافظ",
                Arrays.asList("الوداع", "پھر ملیں گے"));

        translationBO.updateTranslationQuestion(question.getId(), PROMPT, "خداحافظ", "خدا حافظ",
                Arrays.asList("پھر ملیں گے", "الوداع"));

        assertEquals(Arrays.asList("پھر ملیں گے", "الوداع"),
                translationBO.getTranslationQuestion(question.getId()).getAlternativeTranslations());
    }

    @Test
    void updateQuestion_valid_changesSourceAndModel() throws Exception {
        TranslationQuestionDTO question = translationBO.addTranslationQuestion(CHAPTER, PROMPT, "آب", "پانی", null);

        translationBO.updateTranslationQuestion(question.getId(), PROMPT, "آب سرد", "ٹھنڈا پانی", null);

        TranslationQuestionDTO saved = translationBO.getTranslationQuestion(question.getId());
        assertEquals("آب سرد", saved.getSourceText());
        assertEquals("ٹھنڈا پانی", saved.getModelTranslation());
    }

    @Test
    void updateQuestion_invalid_keepsTheLastValidVersion() throws Exception {
        TranslationQuestionDTO question = translationBO.addTranslationQuestion(CHAPTER, PROMPT, "آب", "پانی",
                Arrays.asList("جل"));

        assertThrows(BusinessException.class,
                () -> translationBO.updateTranslationQuestion(question.getId(), PROMPT, "آب", " ", null));

        TranslationQuestionDTO saved = translationBO.getTranslationQuestion(question.getId());
        assertEquals("پانی", saved.getModelTranslation());
        assertEquals(Arrays.asList("جل"), saved.getAlternativeTranslations());
    }

    // =============== common question rules (SRS 13) for this type ===============

    @Test
    void addQuestion_missingChapter_isRejectedAndNothingSaved() {
        assertEquals("chapter", fieldOf(() -> translationBO.addTranslationQuestion("missing", PROMPT, "s", "m", null)));
        assertEquals("chapter", fieldOf(() -> translationBO.addTranslationQuestion(" ", PROMPT, "s", "m", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_typeNotSelectedForTheChapter_isRejected() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.MULTIPLE_CHOICE));

        assertEquals("exerciseType", fieldOf(() -> translationBO.addTranslationQuestion(CHAPTER, PROMPT, "s", "m", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void questions_belongToTheirOwnChapterAndType() throws Exception {
        addValid(CHAPTER, "mine");
        addValid(OTHER_CHAPTER, "other chapter");
        putQuestionOfAnotherType("m1", CHAPTER, 50);

        List<TranslationQuestionDTO> questions = translationBO.getTranslationQuestions(CHAPTER);

        assertEquals(1, questions.size());
        assertEquals(CHAPTER, questions.get(0).getChapterId());
        assertEquals(ExerciseType.TRANSLATION, questions.get(0).getExerciseType());
    }

    @Test
    void getQuestion_unknownId_isRejected() {
        assertEquals("question", fieldOf(() -> translationBO.getTranslationQuestion("missing")));
    }

    @Test
    void newQuestion_takesTheNextFreePosition_afterOtherTypes() throws Exception {
        putQuestionOfAnotherType("m1", CHAPTER, 1);

        QuestionDTO first = addValid(CHAPTER, "a");
        QuestionDTO second = addValid(CHAPTER, "b");

        assertEquals(2, first.getDisplayOrder());
        assertEquals(3, second.getDisplayOrder());
    }

    @Test
    void reorderQuestions_savesTheNewOrderAndKeepsOtherTypesInPlace() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        putQuestionOfAnotherType("m1", CHAPTER, 2);
        QuestionDTO b = addValid(CHAPTER, "b");
        QuestionDTO c = addValid(CHAPTER, "c");

        translationBO.reorderQuestions(CHAPTER, Arrays.asList(c.getId(), a.getId(), b.getId()));

        assertEquals(Arrays.asList("c", "a", "b"), prompts(translationBO.getTranslationQuestions(CHAPTER)));
        assertEquals(2, stubs.questionDAO.rows.get("m1").getDisplayOrder());
        assertPositionsUnique();
    }

    @Test
    void reorderQuestions_invalidList_isRejectedAndOrderUnchanged() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        assertEquals("order", fieldOf(() -> translationBO.reorderQuestions(CHAPTER, null)));
        assertEquals("order", fieldOf(() -> translationBO.reorderQuestions(CHAPTER, Arrays.asList(b.getId()))));
        assertEquals("order", fieldOf(() -> translationBO.reorderQuestions(CHAPTER,
                Arrays.asList(a.getId(), "unknown"))));

        assertEquals(Arrays.asList("a", "b"), prompts(translationBO.getTranslationQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_upAndDown_changesTheSavedOrder() throws Exception {
        addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        translationBO.moveQuestion(CHAPTER, b.getId(), true);
        assertEquals(Arrays.asList("b", "a"), prompts(translationBO.getTranslationQuestions(CHAPTER)));

        translationBO.moveQuestion(CHAPTER, b.getId(), false);
        assertEquals(Arrays.asList("a", "b"), prompts(translationBO.getTranslationQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_firstUpOrLastDown_changesNothing() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        translationBO.moveQuestion(CHAPTER, a.getId(), true);
        translationBO.moveQuestion(CHAPTER, b.getId(), false);

        assertEquals(Arrays.asList("a", "b"), prompts(translationBO.getTranslationQuestions(CHAPTER)));
    }

    @Test
    void deleteQuestion_cancelled_keepsTheQuestionAndItsTranslations() throws Exception {
        TranslationQuestionDTO question = addValid(CHAPTER, "keep me");

        assertFalse(translationBO.deleteTranslationQuestion(question.getId(), false));

        assertEquals(2, translationBO.getTranslationQuestion(question.getId()).getAcceptedAnswers().size());
    }

    @Test
    void deleteQuestion_confirmed_removesTheQuestionWithAllItsAcceptedTranslations() throws Exception {
        TranslationQuestionDTO question = addValid(CHAPTER, "delete me");
        addValid(CHAPTER, "stays");

        assertTrue(translationBO.deleteTranslationQuestion(question.getId(), true));

        assertFalse(stubs.questionDAO.rows.containsKey(question.getId()));
        assertThrows(BusinessException.class, () -> translationBO.getTranslationQuestion(question.getId()));
        assertEquals(1, translationBO.getTranslationQuestions(CHAPTER).size());
    }

    @Test
    void deleteQuestion_unknownQuestion_isRejected() {
        assertThrows(BusinessException.class, () -> translationBO.deleteTranslationQuestion("missing", true));
    }

    @Test
    void questionOperations_doNotChangeInstructionalContentOrGlossary() throws Exception {
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "آب", "پانی"));
        dal.saveStructure(CHAPTER, Arrays.asList(new ChapterComponentDTO("c1", CHAPTER, ComponentType.EXAMPLES, 1)));
        dal.saveContent(new ComponentContentDTO("c1", "مثال"));

        TranslationQuestionDTO question = addValid(CHAPTER, "q");
        translationBO.updateTranslationQuestion(question.getId(), "q2", "آب", "پانی", null);
        translationBO.deleteTranslationQuestion(question.getId(), true);

        assertEquals("پانی", dal.getGlossaryEntryById("g1").getUrduMeaning());
        assertEquals("مثال", dal.getContent("c1").getText());
    }

    @Test
    void facade_forwardsTranslationOperationsToTheBO() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);

        TranslationQuestionDTO added = facade.addTranslationQuestion(CHAPTER, "p", "سلام", "السلام علیکم", null);
        facade.addTranslationQuestion(CHAPTER, "p2", "آب", "پانی", null);
        facade.moveTranslationQuestion(CHAPTER, added.getId(), false);

        assertEquals(Arrays.asList("p2", "p"), prompts(facade.getTranslationQuestions(CHAPTER)));
        assertTrue(facade.deleteTranslationQuestion(added.getId(), true));
        assertEquals(1, facade.getTranslationQuestions(CHAPTER).size());
    }

    @Test
    void facade_tellsObserversWhenTranslationQuestionsChange() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        facade.addObserver(new Observer() {
            @Override
            public void update(LearningEventSource source) {
                events.add(source.getLastEvent());   // OBSERVER: pull the event from the subject
            }
        });

        TranslationQuestionDTO added = facade.addTranslationQuestion(CHAPTER, "p", "سلام", "السلام علیکم", null);
        facade.deleteTranslationQuestion(added.getId(), false);   // cancelled: nothing changes, so no event

        assertEquals(1, events.size());
        assertEquals(LearningEvent.Kind.QUESTIONS_CHANGED, events.get(0).getKind());
        assertEquals(ExerciseType.TRANSLATION, events.get(0).getExerciseType());
        assertEquals(CHAPTER, events.get(0).getChapterId());
    }

    // =============== helpers ===============

    private TranslationQuestionDTO addValid(String chapterId, String prompt) throws BusinessException {
        return translationBO.addTranslationQuestion(chapterId, prompt, "سلام", "السلام علیکم", Arrays.asList("آداب"));
    }

    /** A question of another exercise type in the same chapter (only its common data is needed). */
    private void putQuestionOfAnotherType(String id, String chapterId, int position) {
        stubs.questionDAO.rows.put(id, new QuestionDTO(id, chapterId, ExerciseType.MULTIPLE_CHOICE, position, "other"));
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
