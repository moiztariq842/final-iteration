package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UC-09 Manage Persian-typing questions - unit tests (Muhammad Ahmed, 24F-3080).
 * Covers required prompts and model answers, blank and normalized-duplicate alternatives, ordering,
 * editing, deletion confirmation (SRS 14) and the common question rules for this type.
 */
class PersianTypingQuestionBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";
    private static final String PROMPT = "«کتاب» کو فارسی میں لکھیں";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private PersianTypingQuestionBO typingBO;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        typingBO = new PersianTypingQuestionBO(dal, new PersianTextNormalizer());
        dal.addChapter(new ChapterDTO(CHAPTER, "Books"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.PERSIAN_TYPING));
        dal.saveExerciseTypes(OTHER_CHAPTER, Arrays.asList(ExerciseType.PERSIAN_TYPING));
    }

    // =============== Persian-typing rules ===============

    @Test
    void addQuestion_valid_isSavedWithModelFirstAndAlternativesInOrder() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Arrays.asList("کتابها", "کتاب‌ها"));

        PersianTypingQuestionDTO saved = typingBO.getPersianTypingQuestion(added.getId());
        assertEquals("کتاب", saved.getModelAnswer());
        assertEquals(Arrays.asList("کتاب", "کتابها", "کتاب‌ها"), saved.getAcceptedAnswers());
        assertEquals(ExerciseType.PERSIAN_TYPING, saved.getExerciseType());
    }

    @Test
    void addQuestion_withoutAlternatives_isAllowed() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب", null);
        assertTrue(added.getAlternativeAnswers().isEmpty());
    }

    @Test
    void answersAreSavedExactlyAsTyped_onlyOuterSpacesRemoved() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "  مِی‌خواهم  ", null);
        assertEquals("مِی‌خواهم", typingBO.getPersianTypingQuestion(added.getId()).getModelAnswer());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void addQuestion_blankPrompt_isRejected(String prompt) {
        assertEquals("prompt", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, prompt, "کتاب", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "؟!"})
    void addQuestion_missingModelAnswer_isRejected(String model) {
        assertEquals("modelAnswer", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, model, null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_blankAlternative_isRejected() {
        assertEquals("alternatives", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Arrays.asList("کتابها", "  "))));
    }

    @Test
    void addQuestion_alternativeThatIsOnlyPunctuation_isRejected() {
        assertEquals("alternatives", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Collections.singletonList("؟"))));
    }

    @Test
    void addQuestion_alternativeEqualToModelAfterNormalization_isRejected() {
        // Arabic ك, a diacritic and an exclamation mark - still the same word as the model answer
        assertEquals("alternatives", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Collections.singletonList("كِتاب!"))));
    }

    @Test
    void addQuestion_twoAlternativesEqualAfterNormalization_areRejected() {
        assertEquals("alternatives", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Arrays.asList("کتابی", "  كتابي  "))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void updateQuestion_valid_changesPromptAnswersAndKeepsPosition() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب", null);
        int position = added.getDisplayOrder();

        typingBO.updatePersianTypingQuestion(added.getId(), "new prompt", "دفتر", Arrays.asList("دفترچه"));

        PersianTypingQuestionDTO saved = typingBO.getPersianTypingQuestion(added.getId());
        assertEquals("new prompt", saved.getPrompt());
        assertEquals(Arrays.asList("دفتر", "دفترچه"), saved.getAcceptedAnswers());
        assertEquals(position, saved.getDisplayOrder());
    }

    @Test
    void updateQuestion_reorderedAlternatives_areSavedInTheNewOrder() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Arrays.asList("الف", "ب"));
        typingBO.updatePersianTypingQuestion(added.getId(), PROMPT, "کتاب", Arrays.asList("ب", "الف"));
        assertEquals(Arrays.asList("ب", "الف"), typingBO.getPersianTypingQuestion(added.getId()).getAlternativeAnswers());
    }

    @Test
    void updateQuestion_invalid_keepsTheLastValidVersion() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب", null);
        fieldOf(() -> typingBO.updatePersianTypingQuestion(added.getId(), PROMPT, "", null));
        assertEquals("کتاب", typingBO.getPersianTypingQuestion(added.getId()).getModelAnswer());
    }

    @Test
    void updateQuestion_unknownQuestion_isRejected() {
        assertEquals("question", fieldOf(() -> typingBO.updatePersianTypingQuestion("nope", PROMPT, "کتاب", null)));
    }

    // =============== common question rules for this type ===============

    @Test
    void addQuestion_missingChapter_isRejectedAndNothingSaved() {
        assertEquals("chapter", fieldOf(() -> typingBO.addPersianTypingQuestion("no-such", PROMPT, "کتاب", null)));
        assertTrue(stubs.questionDAO.rows.isEmpty());                                         // BR-01
    }

    @Test
    void addQuestion_typeNotSelectedForTheChapter_isRejected() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Collections.<ExerciseType>emptyList());
        assertEquals("exerciseType", fieldOf(() -> typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب", null)));
    }

    @Test
    void questions_belongToTheirOwnChapter() throws Exception {
        typingBO.addPersianTypingQuestion(CHAPTER, "first", "یک", null);
        typingBO.addPersianTypingQuestion(OTHER_CHAPTER, "other", "دو", null);
        assertEquals(Collections.singletonList("first"), prompts(typingBO.getPersianTypingQuestions(CHAPTER)));
    }

    @Test
    void newQuestion_takesTheNextFreePosition_afterOtherTypes() throws Exception {
        dal.addTranslationQuestion(new edu.persianlearningapp.dto.TranslationQuestionDTO("t1", CHAPTER, 1, "t",
                "سلام", "سلام", null));
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب", null);
        assertEquals(2, added.getDisplayOrder());                                              // BR-04
    }

    @Test
    void moveQuestion_upAndDown_changesTheSavedOrder() throws Exception {
        typingBO.addPersianTypingQuestion(CHAPTER, "first", "یک", null);
        PersianTypingQuestionDTO second = typingBO.addPersianTypingQuestion(CHAPTER, "second", "دو", null);

        typingBO.movePersianTypingQuestion(CHAPTER, second.getId(), true);                    // FR-PT-07
        assertEquals(Arrays.asList("second", "first"), prompts(typingBO.getPersianTypingQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_firstUp_changesNothing() throws Exception {
        PersianTypingQuestionDTO first = typingBO.addPersianTypingQuestion(CHAPTER, "first", "یک", null);
        typingBO.addPersianTypingQuestion(CHAPTER, "second", "دو", null);
        typingBO.movePersianTypingQuestion(CHAPTER, first.getId(), true);
        assertEquals(Arrays.asList("first", "second"), prompts(typingBO.getPersianTypingQuestions(CHAPTER)));
    }

    @Test
    void deleteQuestion_cancelled_keepsTheQuestionAndItsAnswers() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Arrays.asList("کتابها"));
        assertFalse(typingBO.deletePersianTypingQuestion(added.getId(), false));               // BR-04
        assertEquals(2, typingBO.getPersianTypingQuestion(added.getId()).getAcceptedAnswers().size());
    }

    @Test
    void deleteQuestion_confirmed_removesTheQuestionWithAllItsAnswers() throws Exception {
        PersianTypingQuestionDTO added = typingBO.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب",
                Arrays.asList("کتابها"));
        assertTrue(typingBO.deletePersianTypingQuestion(added.getId(), true));                 // BR-05
        assertTrue(stubs.questionDAO.rows.isEmpty());
        assertEquals("question", fieldOf(() -> typingBO.getPersianTypingQuestion(added.getId())));
    }

    @Test
    void deleteQuestion_unknownQuestion_isRejected() {
        assertEquals("question", fieldOf(() -> typingBO.deletePersianTypingQuestion("nope", true)));
    }

    @Test
    void facade_tellsObserversWhenPersianTypingQuestionsChange() throws Exception {
        BusinessFacade facade = new BusinessFacade(dal);
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        facade.addObserver(source -> events.add(source.getLastEvent()));

        facade.addPersianTypingQuestion(CHAPTER, PROMPT, "کتاب", null);

        assertEquals(1, events.size());
        assertEquals(LearningEvent.Kind.QUESTIONS_CHANGED, events.get(0).getKind());
        assertEquals(ExerciseType.PERSIAN_TYPING, events.get(0).getExerciseType());
    }

    // =============== helpers ===============

    private static List<String> prompts(List<? extends QuestionDTO> questions) {
        List<String> prompts = new ArrayList<String>();
        for (QuestionDTO question : questions) {
            prompts.add(question.getPrompt());
        }
        return prompts;
    }

    private interface Action {
        void run() throws BusinessException;
    }

    private static String fieldOf(Action action) {
        return assertThrows(BusinessException.class, action::run).getField();
    }
}
