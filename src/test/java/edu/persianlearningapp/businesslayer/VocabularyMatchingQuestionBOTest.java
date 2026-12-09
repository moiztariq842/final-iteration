package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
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
 * UC-06 Manage vocabulary-matching questions - unit tests (Wabil Rehman, 24F-3117).
 * Covers the vocabulary-matching rules (SRS 13) and the common question rules for this type.
 */
class VocabularyMatchingQuestionBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private VocabularyMatchingQuestionBO matchingBO;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        matchingBO = new VocabularyMatchingQuestionBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Family"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.VOCABULARY_MATCHING));
        dal.saveExerciseTypes(OTHER_CHAPTER, Arrays.asList(ExerciseType.VOCABULARY_MATCHING));
    }

    // =============== vocabulary-matching rules ===============

    @Test
    void addQuestion_valid_isSavedWithPairsInOrder() throws Exception {
        VocabularyMatchingQuestionDTO added = matchingBO.addVocabularyMatchingQuestion(CHAPTER, "الفاظ کو ان کے معنی سے ملائیں",
                pairs("پدر", "باپ", "مادر", "ماں", "برادر", "بھائی"));

        VocabularyMatchingQuestionDTO saved = matchingBO.getVocabularyMatchingQuestion(added.getId());
        assertEquals(Arrays.asList("پدر = باپ", "مادر = ماں", "برادر = بھائی"), describe(saved.getPairs()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void addQuestion_blankPrompt_isRejected(String prompt) {
        BusinessException e = assertThrows(BusinessException.class,
                () -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, prompt, pairs("a", "1", "b", "2")));

        assertEquals("prompt", e.getField());
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_fewerThanTwoPairs_isRejected() {
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p", null)));
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("پدر", "باپ"))));
    }

    @Test
    void addQuestion_incompletePair_isRejected() {
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("a", "1", " ", "2"))));
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("a", "1", "b", ""))));
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p",
                Arrays.asList(new MatchingPairDTO(null, "a", "1"), null))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_duplicatePair_isRejected() {
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p",
                pairs("Pedar", "father", "  pedar ", "Father"))));
    }

    @Test
    void addQuestion_sameLeftItemWithTwoMeanings_isRejectedAsConflicting() {
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p",
                pairs("خواهر", "بہن", "خواهر", "بیٹی"))));
    }

    @Test
    void addQuestion_sameRightItemForTwoWords_isRejectedAsConflicting() {
        assertEquals("pairs", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p",
                pairs("پدر", "باپ", "بابا", "باپ"))));
    }

    @Test
    void updateQuestion_newPairOrder_isSaved() throws Exception {
        VocabularyMatchingQuestionDTO question = matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("a", "1", "b", "2", "c", "3"));
        List<MatchingPairDTO> saved = matchingBO.getVocabularyMatchingQuestion(question.getId()).getPairs();

        matchingBO.updateVocabularyMatchingQuestion(question.getId(), "p", Arrays.asList(saved.get(2), saved.get(0), saved.get(1)));

        assertEquals(Arrays.asList("c = 3", "a = 1", "b = 2"),
                describe(matchingBO.getVocabularyMatchingQuestion(question.getId()).getPairs()));
    }

    @Test
    void updateQuestion_invalid_keepsTheLastValidVersion() throws Exception {
        VocabularyMatchingQuestionDTO question = matchingBO.addVocabularyMatchingQuestion(CHAPTER, "valid", pairs("a", "1", "b", "2"));

        assertThrows(BusinessException.class,
                () -> matchingBO.updateVocabularyMatchingQuestion(question.getId(), "changed", pairs("a", "1", "a", "9")));

        VocabularyMatchingQuestionDTO saved = matchingBO.getVocabularyMatchingQuestion(question.getId());
        assertEquals("valid", saved.getPrompt());
        assertEquals(Arrays.asList("a = 1", "b = 2"), describe(saved.getPairs()));
    }

    @Test
    void glossaryPairs_comeFromTheChapterGlossary_andTheGlossaryIsNotChanged() throws Exception {
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "پدر", "باپ"));
        dal.addGlossaryEntry(new GlossaryEntryDTO("g2", CHAPTER, "مادر", "ماں"));
        dal.addGlossaryEntry(new GlossaryEntryDTO("g3", OTHER_CHAPTER, "یک", "ایک"));

        List<MatchingPairDTO> fromGlossary = matchingBO.getGlossaryPairsForMatching(CHAPTER);
        assertEquals(Arrays.asList("پدر = باپ", "مادر = ماں"), describe(fromGlossary));

        VocabularyMatchingQuestionDTO question = matchingBO.addVocabularyMatchingQuestion(CHAPTER, "ملائیں", fromGlossary);

        assertEquals(2, matchingBO.getVocabularyMatchingQuestion(question.getId()).getPairs().size());
        assertEquals(2, dal.getGlossaryEntriesByChapter(CHAPTER).size());
        assertEquals("باپ", dal.getGlossaryEntryById("g1").getUrduMeaning());
    }

    @Test
    void glossaryPairs_emptyGlossary_givesEmptyList() throws Exception {
        assertTrue(matchingBO.getGlossaryPairsForMatching(CHAPTER).isEmpty());
    }

    @Test
    void glossaryPairs_unknownChapter_isRejected() {
        assertEquals("chapter", fieldOf(() -> matchingBO.getGlossaryPairsForMatching("missing")));
    }

    // =============== common question rules (SRS 13) for this type ===============

    @Test
    void addQuestion_missingChapter_isRejectedAndNothingSaved() {
        assertEquals("chapter", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion("missing", "p", pairs("a", "1", "b", "2"))));
        assertEquals("chapter", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(" ", "p", pairs("a", "1", "b", "2"))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void addQuestion_typeNotSelectedForTheChapter_isRejected() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.TRANSLATION));

        assertEquals("exerciseType", fieldOf(() -> matchingBO.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("a", "1", "b", "2"))));
        assertTrue(stubs.questionDAO.rows.isEmpty());
    }

    @Test
    void questions_belongToTheirOwnChapterAndType() throws Exception {
        addValid(CHAPTER, "mine");
        addValid(OTHER_CHAPTER, "other chapter");
        putQuestionOfAnotherType("t1", CHAPTER, 50);

        List<VocabularyMatchingQuestionDTO> questions = matchingBO.getVocabularyMatchingQuestions(CHAPTER);

        assertEquals(1, questions.size());
        assertEquals(CHAPTER, questions.get(0).getChapterId());
        assertEquals(ExerciseType.VOCABULARY_MATCHING, questions.get(0).getExerciseType());
    }

    @Test
    void getQuestion_unknownId_isRejected() {
        assertEquals("question", fieldOf(() -> matchingBO.getVocabularyMatchingQuestion("missing")));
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

        matchingBO.reorderQuestions(CHAPTER, Arrays.asList(c.getId(), a.getId(), b.getId()));

        assertEquals(Arrays.asList("c", "a", "b"), prompts(matchingBO.getVocabularyMatchingQuestions(CHAPTER)));
        assertEquals(2, stubs.questionDAO.rows.get("t1").getDisplayOrder());
        assertPositionsUnique();
    }

    @Test
    void reorderQuestions_invalidList_isRejectedAndOrderUnchanged() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        assertEquals("order", fieldOf(() -> matchingBO.reorderQuestions(CHAPTER, null)));
        assertEquals("order", fieldOf(() -> matchingBO.reorderQuestions(CHAPTER, Arrays.asList(a.getId()))));
        assertEquals("order", fieldOf(() -> matchingBO.reorderQuestions(CHAPTER,
                Arrays.asList(b.getId(), "unknown"))));

        assertEquals(Arrays.asList("a", "b"), prompts(matchingBO.getVocabularyMatchingQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_upAndDown_changesTheSavedOrder() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        addValid(CHAPTER, "b");

        matchingBO.moveQuestion(CHAPTER, a.getId(), false);
        assertEquals(Arrays.asList("b", "a"), prompts(matchingBO.getVocabularyMatchingQuestions(CHAPTER)));

        matchingBO.moveQuestion(CHAPTER, a.getId(), true);
        assertEquals(Arrays.asList("a", "b"), prompts(matchingBO.getVocabularyMatchingQuestions(CHAPTER)));
    }

    @Test
    void moveQuestion_firstUpOrLastDown_changesNothing() throws Exception {
        QuestionDTO a = addValid(CHAPTER, "a");
        QuestionDTO b = addValid(CHAPTER, "b");

        matchingBO.moveQuestion(CHAPTER, a.getId(), true);
        matchingBO.moveQuestion(CHAPTER, b.getId(), false);

        assertEquals(Arrays.asList("a", "b"), prompts(matchingBO.getVocabularyMatchingQuestions(CHAPTER)));
    }

    @Test
    void deleteQuestion_cancelled_keepsTheQuestionAndItsPairs() throws Exception {
        VocabularyMatchingQuestionDTO question = addValid(CHAPTER, "keep me");

        assertFalse(matchingBO.deleteVocabularyMatchingQuestion(question.getId(), false));

        assertEquals(2, matchingBO.getVocabularyMatchingQuestion(question.getId()).getPairs().size());
    }

    @Test
    void deleteQuestion_confirmed_removesTheQuestionWithAllItsPairs() throws Exception {
        VocabularyMatchingQuestionDTO question = addValid(CHAPTER, "delete me");
        addValid(CHAPTER, "stays");

        assertTrue(matchingBO.deleteVocabularyMatchingQuestion(question.getId(), true));

        assertFalse(stubs.questionDAO.rows.containsKey(question.getId()));
        assertThrows(BusinessException.class, () -> matchingBO.getVocabularyMatchingQuestion(question.getId()));
        assertEquals(1, matchingBO.getVocabularyMatchingQuestions(CHAPTER).size());
    }

    @Test
    void deleteQuestion_unknownQuestion_isRejected() {
        assertThrows(BusinessException.class, () -> matchingBO.deleteVocabularyMatchingQuestion("missing", true));
    }

    @Test
    void questionOperations_doNotChangeInstructionalContentOrGlossary() throws Exception {
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "پدر", "باپ"));
        dal.saveStructure(CHAPTER, Arrays.asList(new ChapterComponentDTO("c1", CHAPTER, ComponentType.EXAMPLES, 1)));
        dal.saveContent(new ComponentContentDTO("c1", "مثال"));

        VocabularyMatchingQuestionDTO question = addValid(CHAPTER, "q");
        matchingBO.updateVocabularyMatchingQuestion(question.getId(), "q2", pairs("x", "1", "y", "2"));
        matchingBO.deleteVocabularyMatchingQuestion(question.getId(), true);

        assertEquals("باپ", dal.getGlossaryEntryById("g1").getUrduMeaning());
        assertEquals("مثال", dal.getContent("c1").getText());
    }

    @Test
    void facade_forwardsVocabularyMatchingOperationsToTheBO() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);
        dal.addGlossaryEntry(new GlossaryEntryDTO("g1", CHAPTER, "پدر", "باپ"));

        VocabularyMatchingQuestionDTO added = facade.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("a", "1", "b", "2"));
        facade.addVocabularyMatchingQuestion(CHAPTER, "p2", pairs("c", "3", "d", "4"));
        facade.moveVocabularyMatchingQuestion(CHAPTER, added.getId(), false);

        assertEquals(Arrays.asList("p2", "p"), prompts(facade.getVocabularyMatchingQuestions(CHAPTER)));
        assertEquals(1, facade.getGlossaryPairsForMatching(CHAPTER).size());
        assertTrue(facade.deleteVocabularyMatchingQuestion(added.getId(), true));
    }

    @Test
    void facade_tellsObserversWhenVocabularyMatchingQuestionsChange() throws Exception {
        IBusinessFacade facade = new BusinessFacade(dal);
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        facade.addObserver(new Observer() {
            @Override
            public void update(LearningEventSource source) {
                events.add(source.getLastEvent());   // OBSERVER: pull the event from the subject
            }
        });

        VocabularyMatchingQuestionDTO added = facade.addVocabularyMatchingQuestion(CHAPTER, "p", pairs("a", "1", "b", "2"));
        facade.deleteVocabularyMatchingQuestion(added.getId(), false);   // cancelled: nothing changes, so no event

        assertEquals(1, events.size());
        assertEquals(LearningEvent.Kind.QUESTIONS_CHANGED, events.get(0).getKind());
        assertEquals(ExerciseType.VOCABULARY_MATCHING, events.get(0).getExerciseType());
        assertEquals(CHAPTER, events.get(0).getChapterId());
    }

    // =============== helpers ===============

    private VocabularyMatchingQuestionDTO addValid(String chapterId, String prompt) throws BusinessException {
        return matchingBO.addVocabularyMatchingQuestion(chapterId, prompt, pairs("پدر", "باپ", "مادر", "ماں"));
    }

    /** A question of another exercise type in the same chapter (only its common data is needed). */
    private void putQuestionOfAnotherType(String id, String chapterId, int position) {
        stubs.questionDAO.rows.put(id, new QuestionDTO(id, chapterId, ExerciseType.TRANSLATION, position, "other type"));
    }

    /** pairs("left1", "right1", "left2", "right2", ...) */
    private static List<MatchingPairDTO> pairs(String... items) {
        List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();
        for (int i = 0; i + 1 < items.length; i += 2) {
            pairs.add(new MatchingPairDTO(null, items[i], items[i + 1]));
        }
        return pairs;
    }

    private static List<String> describe(List<MatchingPairDTO> pairs) {
        List<String> texts = new ArrayList<String>();
        for (MatchingPairDTO pair : pairs) {
            texts.add(pair.getLeftItem() + " = " + pair.getRightItem());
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
