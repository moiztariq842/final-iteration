package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.businesslayer.LearningEvent.Kind;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
// UC-05 (Moiz Tariq)
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
// UC-06 (Wabil Rehman)
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
// UC-07 (Haroon Noor)
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
// UC-08 (Muhammad Ahmed)
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.ChapterReadingDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultFeedbackDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;

import java.util.List;

/**
 * FACADE CONTROLLER - implementation of IBusinessFacade.
 * The ONLY entry point the Presentation Layer uses to reach the Business Layer.
 *
 * It owns the Business Objects (one per use case) and forwards every request from the UI to
 * the right BO, which uses the IDALFacade:
 *
 *   UI  ->  BusinessFacade  ->  ChapterBO / StructureBO / ContentBO / GlossaryBO            (Iteration 1)
 *                               ExerciseConfigurationBO + one question BO per use case    (Iteration 2)
 *                           ->  IDALFacade
 *
 * After every successful change it publishes a LearningEvent (OBSERVER PATTERN), so the
 * screens that observe the facade refresh themselves. It has no business rules of its own.
 */
public class BusinessFacade implements IBusinessFacade {

    // ---------- Iteration 1 ----------
    private final ChapterBO chapterBO;
    private final StructureBO structureBO;
    private final ContentBO contentBO;
    private final GlossaryBO glossaryBO;
    // ---------- Iteration 2 common ----------
    private final ExerciseConfigurationBO exerciseConfigurationBO;
    private final LearningEventSource events = new LearningEventSource();
    // ---------- Iteration 3 common: one shared text normalizer (SRS 6.1) for every BO that compares typed text ----------
    private final ITextNormalizer normalizer = new PersianTextNormalizer();
    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
    private final MultipleChoiceQuestionBO multipleChoiceQuestionBO;
    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
    private final VocabularyMatchingQuestionBO vocabularyMatchingQuestionBO;
    // ---------- UC-07 Sentence completion (Haroon Noor) ----------
    private final SentenceCompletionQuestionBO sentenceCompletionQuestionBO;
    // ---------- UC-08 Translation (Muhammad Ahmed) ----------
    private final TranslationQuestionBO translationQuestionBO;
    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    private final PersianTypingQuestionBO persianTypingQuestionBO;
    // ---------- UC-10 Browse, select and read a chapter (Haroon Noor) ----------
    private final LearnerChapterBO learnerChapterBO;
    // ---------- UC-11 Attempt a chapter exercise (Wabil Rehman) ----------
    private final ExerciseAttemptBO exerciseAttemptBO;
    // ---------- UC-12 View results and corrective feedback (Moiz Tariq) ----------
    private final ResultFeedbackBO resultFeedbackBO;

    /**
     * The DAL facade is injected from outside (App.main in the program, stub DAOs in the tests),
     * so the business layer depends only on the IDALFacade abstraction (DIP).
     * The BOs are created here because the facade owns and uses them (GRASP Creator).
     */
    public BusinessFacade(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.chapterBO = new ChapterBO(dal);
        this.structureBO = new StructureBO(dal);
        this.contentBO = new ContentBO(dal);
        this.glossaryBO = new GlossaryBO(dal);
        this.exerciseConfigurationBO = new ExerciseConfigurationBO(dal);
        // UC-05 (Moiz Tariq)
        this.multipleChoiceQuestionBO = new MultipleChoiceQuestionBO(dal);
        // UC-06 (Wabil Rehman)
        this.vocabularyMatchingQuestionBO = new VocabularyMatchingQuestionBO(dal);
        // UC-07 (Haroon Noor)
        this.sentenceCompletionQuestionBO = new SentenceCompletionQuestionBO(dal);
        // UC-08 (Muhammad Ahmed)
        this.translationQuestionBO = new TranslationQuestionBO(dal);
        // UC-09 (Muhammad Ahmed)
        this.persianTypingQuestionBO = new PersianTypingQuestionBO(dal, normalizer);
        // UC-10 (Haroon Noor)
        this.learnerChapterBO = new LearnerChapterBO(dal);
        // UC-11 (Wabil Rehman): the five scoring rules of SRS 6.2 share the same normalizer
        this.exerciseAttemptBO = new ExerciseAttemptBO(dal, ExerciseEvaluator.withStandardRules(normalizer));
        // UC-12 (Moiz Tariq)
        this.resultFeedbackBO = new ResultFeedbackBO(new ScoreFormatter());
    }

    // ---------- OBSERVER PATTERN: screens subscribe here ----------

    @Override
    public void addObserver(Observer observer) {
        events.addObserver(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        events.removeObserver(observer);
    }

    /** Tells every observer what changed. Called only after a change has been saved successfully. */
    private void publish(Kind kind, String chapterId, ExerciseType exerciseType) {
        events.publish(new LearningEvent(kind, chapterId, exerciseType));
    }

    // ---------- UC-01 ----------
    @Override
    public ChapterDTO createChapter(String title) throws BusinessException {
        ChapterDTO chapter = chapterBO.createChapter(title);
        publish(Kind.CHAPTER_ADDED, chapter.getId(), null);
        return chapter;
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws BusinessException {
        return chapterBO.getAllChapters();
    }

    @Override
    public ChapterDTO getChapter(String chapterId) throws BusinessException {
        return chapterBO.getChapter(chapterId);
    }

    @Override
    public ChapterDTO renameChapter(String chapterId, String newTitle) throws BusinessException {
        ChapterDTO chapter = chapterBO.renameChapter(chapterId, newTitle);
        publish(Kind.CHAPTER_RENAMED, chapterId, null);
        return chapter;
    }

    @Override
    public boolean deleteChapter(String chapterId, boolean confirmed) throws BusinessException {
        boolean deleted = chapterBO.deleteChapter(chapterId, confirmed);
        if (deleted) {
            publish(Kind.CHAPTER_DELETED, chapterId, null);
        }
        return deleted;
    }

    // ---------- UC-02 ----------
    @Override
    public List<ComponentType> getSupportedComponents() {
        return structureBO.getSupportedComponents();
    }

    @Override
    public List<ChapterComponentDTO> getChapterStructure(String chapterId) throws BusinessException {
        return structureBO.getChapterStructure(chapterId);
    }

    @Override
    public List<ChapterComponentDTO> saveChapterStructure(String chapterId, List<ComponentType> orderedTypes)
            throws BusinessException {
        List<ChapterComponentDTO> saved = structureBO.saveChapterStructure(chapterId, orderedTypes);
        publish(Kind.STRUCTURE_CHANGED, chapterId, null);
        return saved;
    }

    @Override
    public List<ComponentType> moveComponentUp(List<ComponentType> order, ComponentType type) {
        return structureBO.moveComponentUp(order, type);
    }

    @Override
    public List<ComponentType> moveComponentDown(List<ComponentType> order, ComponentType type) {
        return structureBO.moveComponentDown(order, type);
    }

    // ---------- UC-03 ----------
    @Override
    public List<ChapterComponentDTO> getComponentsForEditing(String chapterId) throws BusinessException {
        return contentBO.getComponentsForEditing(chapterId);
    }

    @Override
    public String getComponentContent(String componentId) throws BusinessException {
        return contentBO.getComponentContent(componentId);
    }

    @Override
    public void saveComponentContent(String componentId, String text) throws BusinessException {
        contentBO.saveComponentContent(componentId, text);
        publish(Kind.CONTENT_CHANGED, null, null);
    }

    @Override
    public void removeComponentContent(String componentId) throws BusinessException {
        contentBO.removeComponentContent(componentId);
        publish(Kind.CONTENT_CHANGED, null, null);
    }

    @Override
    public List<ChapterComponentDTO> getIncompleteComponents(String chapterId) throws BusinessException {
        return contentBO.getIncompleteComponents(chapterId);
    }

    @Override
    public boolean isChapterComplete(String chapterId) throws BusinessException {
        return contentBO.isChapterComplete(chapterId);
    }

    // ---------- UC-04 ----------
    @Override
    public GlossaryEntryDTO addGlossaryEntry(String chapterId, String persianWord, String urduMeaning)
            throws BusinessException {
        GlossaryEntryDTO entry = glossaryBO.addGlossaryEntry(chapterId, persianWord, urduMeaning);
        publish(Kind.GLOSSARY_CHANGED, chapterId, null);
        return entry;
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntries(String chapterId) throws BusinessException {
        return glossaryBO.getGlossaryEntries(chapterId);
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntry(String entryId) throws BusinessException {
        return glossaryBO.getGlossaryEntry(entryId);
    }

    @Override
    public GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning)
            throws BusinessException {
        GlossaryEntryDTO entry = glossaryBO.updateGlossaryEntry(entryId, persianWord, urduMeaning);
        publish(Kind.GLOSSARY_CHANGED, entry.getChapterId(), null);
        return entry;
    }

    @Override
    public boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws BusinessException {
        boolean deleted = glossaryBO.deleteGlossaryEntry(entryId, confirmed);
        if (deleted) {
            publish(Kind.GLOSSARY_CHANGED, null, null);
        }
        return deleted;
    }

    // =================== Iteration 2 ===================

    // ---------- Iteration 2 common: exercise configuration ----------
    @Override
    public List<ExerciseType> getSupportedExerciseTypes() {
        return exerciseConfigurationBO.getSupportedExerciseTypes();
    }

    @Override
    public List<ExerciseType> getChapterExerciseTypes(String chapterId) throws BusinessException {
        return exerciseConfigurationBO.getChapterExerciseTypes(chapterId);
    }

    @Override
    public List<ExerciseType> saveChapterExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes)
            throws BusinessException {
        List<ExerciseType> saved = exerciseConfigurationBO.saveChapterExerciseTypes(chapterId, exerciseTypes);
        publish(Kind.EXERCISE_TYPES_CHANGED, chapterId, null);
        return saved;
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestions(String chapterId) throws BusinessException {
        return multipleChoiceQuestionBO.getMultipleChoiceQuestions(chapterId);
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestion(String questionId) throws BusinessException {
        return multipleChoiceQuestionBO.getMultipleChoiceQuestion(questionId);
    }

    @Override
    public MultipleChoiceQuestionDTO addMultipleChoiceQuestion(String chapterId, String prompt,
                                                            List<AnswerOptionDTO> options) throws BusinessException {
        MultipleChoiceQuestionDTO question =
                multipleChoiceQuestionBO.addMultipleChoiceQuestion(chapterId, prompt, options);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.MULTIPLE_CHOICE);
        return question;
    }

    @Override
    public MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt,
                                                               List<AnswerOptionDTO> options) throws BusinessException {
        MultipleChoiceQuestionDTO question =
                multipleChoiceQuestionBO.updateMultipleChoiceQuestion(questionId, prompt, options);
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.MULTIPLE_CHOICE);
        return question;
    }

    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = multipleChoiceQuestionBO.deleteMultipleChoiceQuestion(questionId, confirmed);
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.MULTIPLE_CHOICE);
        }
        return deleted;
    }

    @Override
    public void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        multipleChoiceQuestionBO.moveMultipleChoiceQuestion(chapterId, questionId, up);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.MULTIPLE_CHOICE);
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestions(String chapterId)
            throws BusinessException {
        return vocabularyMatchingQuestionBO.getVocabularyMatchingQuestions(chapterId);
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(String questionId) throws BusinessException {
        return vocabularyMatchingQuestionBO.getVocabularyMatchingQuestion(questionId);
    }

    @Override
    public VocabularyMatchingQuestionDTO addVocabularyMatchingQuestion(String chapterId, String prompt,
                                                                    List<MatchingPairDTO> pairs)
            throws BusinessException {
        VocabularyMatchingQuestionDTO question =
                vocabularyMatchingQuestionBO.addVocabularyMatchingQuestion(chapterId, prompt, pairs);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.VOCABULARY_MATCHING);
        return question;
    }

    @Override
    public VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt,
                                                                       List<MatchingPairDTO> pairs)
            throws BusinessException {
        VocabularyMatchingQuestionDTO question =
                vocabularyMatchingQuestionBO.updateVocabularyMatchingQuestion(questionId, prompt, pairs);
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.VOCABULARY_MATCHING);
        return question;
    }

    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = vocabularyMatchingQuestionBO.deleteVocabularyMatchingQuestion(questionId, confirmed);
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.VOCABULARY_MATCHING);
        }
        return deleted;
    }

    @Override
    public void moveVocabularyMatchingQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        vocabularyMatchingQuestionBO.moveVocabularyMatchingQuestion(chapterId, questionId, up);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.VOCABULARY_MATCHING);
    }

    @Override
    public List<MatchingPairDTO> getGlossaryPairsForMatching(String chapterId) throws BusinessException {
        return vocabularyMatchingQuestionBO.getGlossaryPairsForMatching(chapterId);
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------
    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestions(String chapterId)
            throws BusinessException {
        return sentenceCompletionQuestionBO.getSentenceCompletionQuestions(chapterId);
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestion(String questionId) throws BusinessException {
        return sentenceCompletionQuestionBO.getSentenceCompletionQuestion(questionId);
    }

    @Override
    public SentenceCompletionQuestionDTO addSentenceCompletionQuestion(String chapterId, String prompt,
                                                                    String sentence, String modelCompletion,
                                                                    List<String> alternatives)
            throws BusinessException {
        SentenceCompletionQuestionDTO question = sentenceCompletionQuestionBO.addSentenceCompletionQuestion(
                chapterId, prompt, sentence, modelCompletion, alternatives);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.SENTENCE_COMPLETION);
        return question;
    }

    @Override
    public SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt,
                                                                       String sentence, String modelCompletion,
                                                                       List<String> alternatives)
            throws BusinessException {
        SentenceCompletionQuestionDTO question = sentenceCompletionQuestionBO.updateSentenceCompletionQuestion(
                questionId, prompt, sentence, modelCompletion, alternatives);
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.SENTENCE_COMPLETION);
        return question;
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = sentenceCompletionQuestionBO.deleteSentenceCompletionQuestion(questionId, confirmed);
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.SENTENCE_COMPLETION);
        }
        return deleted;
    }

    @Override
    public void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        sentenceCompletionQuestionBO.moveSentenceCompletionQuestion(chapterId, questionId, up);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.SENTENCE_COMPLETION);
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------
    @Override
    public List<TranslationQuestionDTO> getTranslationQuestions(String chapterId) throws BusinessException {
        return translationQuestionBO.getTranslationQuestions(chapterId);
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestion(String questionId) throws BusinessException {
        return translationQuestionBO.getTranslationQuestion(questionId);
    }

    @Override
    public TranslationQuestionDTO addTranslationQuestion(String chapterId, String prompt, String sourceText,
                                                      String modelTranslation, List<String> alternatives)
            throws BusinessException {
        TranslationQuestionDTO question = translationQuestionBO.addTranslationQuestion(
                chapterId, prompt, sourceText, modelTranslation, alternatives);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.TRANSLATION);
        return question;
    }

    @Override
    public TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText,
                                                         String modelTranslation, List<String> alternatives)
            throws BusinessException {
        TranslationQuestionDTO question = translationQuestionBO.updateTranslationQuestion(
                questionId, prompt, sourceText, modelTranslation, alternatives);
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.TRANSLATION);
        return question;
    }

    @Override
    public boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = translationQuestionBO.deleteTranslationQuestion(questionId, confirmed);
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.TRANSLATION);
        }
        return deleted;
    }

    @Override
    public void moveTranslationQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        translationQuestionBO.moveTranslationQuestion(chapterId, questionId, up);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.TRANSLATION);
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestions(String chapterId) throws BusinessException {
        return persianTypingQuestionBO.getPersianTypingQuestions(chapterId);
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestion(String questionId) throws BusinessException {
        return persianTypingQuestionBO.getPersianTypingQuestion(questionId);
    }

    @Override
    public PersianTypingQuestionDTO addPersianTypingQuestion(String chapterId, String prompt, String modelAnswer,
                                                             List<String> alternatives) throws BusinessException {
        PersianTypingQuestionDTO question =
                persianTypingQuestionBO.addPersianTypingQuestion(chapterId, prompt, modelAnswer, alternatives);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.PERSIAN_TYPING);
        return question;
    }

    @Override
    public PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer,
                                                                List<String> alternatives) throws BusinessException {
        PersianTypingQuestionDTO question =
                persianTypingQuestionBO.updatePersianTypingQuestion(questionId, prompt, modelAnswer, alternatives);
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.PERSIAN_TYPING);
        return question;
    }

    @Override
    public boolean deletePersianTypingQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = persianTypingQuestionBO.deletePersianTypingQuestion(questionId, confirmed);
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.PERSIAN_TYPING);
        }
        return deleted;
    }

    @Override
    public void movePersianTypingQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        persianTypingQuestionBO.movePersianTypingQuestion(chapterId, questionId, up);
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.PERSIAN_TYPING);
    }

    // ---------- UC-10 Browse, select and read a chapter (Haroon Noor) - read only, so no events ----------
    @Override
    public List<ChapterDTO> getAvailableChapters() throws BusinessException {
        return learnerChapterBO.getAvailableChapters();
    }

    @Override
    public ChapterReadingDTO openChapter(String chapterId) throws BusinessException {
        return learnerChapterBO.openChapter(chapterId);
    }

    // ---------- UC-11 Attempt a chapter exercise (Wabil Rehman) - nothing is stored, so no events ----------
    @Override
    public List<QuestionDTO> startAttempt(String chapterId) throws BusinessException {
        return exerciseAttemptBO.startAttempt(chapterId);
    }

    @Override
    public String getAttemptChapterTitle() throws BusinessException {
        return exerciseAttemptBO.getAttemptChapterTitle();
    }

    @Override
    public AttemptStatus getAttemptStatus() throws BusinessException {
        return exerciseAttemptBO.getAttemptStatus();
    }

    @Override
    public int getCurrentQuestionIndex() throws BusinessException {
        return exerciseAttemptBO.getCurrentQuestionIndex();
    }

    @Override
    public void moveToQuestion(int index) throws BusinessException {
        exerciseAttemptBO.moveToQuestion(index);
    }

    @Override
    public void saveResponse(ResponseDTO response) throws BusinessException {
        exerciseAttemptBO.saveResponse(response);
    }

    @Override
    public ResponseDTO getResponse(String questionId) throws BusinessException {
        return exerciseAttemptBO.getResponse(questionId);
    }

    @Override
    public List<QuestionDTO> getUnansweredQuestions() throws BusinessException {
        return exerciseAttemptBO.getUnansweredQuestions();
    }

    @Override
    public List<QuestionDTO> requestSubmission() throws BusinessException {
        return exerciseAttemptBO.requestSubmission();
    }

    @Override
    public void cancelSubmission() throws BusinessException {
        exerciseAttemptBO.cancelSubmission();
    }

    @Override
    public ExerciseResultDTO confirmSubmission() throws BusinessException {
        return exerciseAttemptBO.confirmSubmission();
    }

    // ---------- UC-12 View results and corrective feedback (Moiz Tariq) - read only ----------
    @Override
    public ResultFeedbackDTO buildFeedback(ExerciseResultDTO result) throws BusinessException {
        return resultFeedbackBO.buildFeedback(result);
    }
}
