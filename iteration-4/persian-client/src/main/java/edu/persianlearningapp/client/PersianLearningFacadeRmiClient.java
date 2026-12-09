package edu.persianlearningapp.client;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.businesslayer.LearningEvent;
import edu.persianlearningapp.businesslayer.LearningEvent.Kind;
import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.businesslayer.Observer;
import edu.persianlearningapp.contract.RemotePersianLearningFacade;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterReadingDTO;
import edu.persianlearningapp.dto.ComponentType;
import edu.persianlearningapp.dto.ExercisePresentationDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseSubmissionDTO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.ResultFeedbackDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.ServerStatusDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.rmi.RemoteException;
import java.util.List;

/**
 * Iteration 4 (WP-03, Haroon Noor): CLIENT-SIDE ADAPTER (Adapter pattern) - the RMI stub made to look like the
 * local IBusinessFacade, so every Iteration 1-3 screen works unchanged against a server on another laptop.
 *
 * It wraps the stub (the PROXY that RMI generates at run time, obtained from the registry by RmiConnector)
 * and for every method:
 *   - calls the same remote method (one call - the screens already use coarse-grained operations);
 *   - lets a BusinessException through unchanged (validation, business rule, conflict, server fault);
 *   - turns a RemoteException (network, server down, timeout, ...) into the UNCHECKED RemoteAccessException,
 *     so the screens never see java.rmi types - the transport failure stays a different kind of failure;
 *   - after a successful change publishes the same LearningEvent BusinessFacade publishes on the server, to
 *     this client's own observers (OBSERVER PATTERN): the screens of this window refresh as in Iteration 3.
 *     Changes made by OTHER clients are detected by polling the data revision (ConnectionStatusBar).
 * Nothing here is ever retried automatically: a change may already have been applied when the reply was lost.
 */
public class PersianLearningFacadeRmiClient implements IBusinessFacade, IServerConnection {

    private final RmiConnector connector;
    private final LearningEventSource events;

    /**
     * @param connector finds (and re-finds) the server's stub
     * @param events    where this client's events go; the Swing client passes an EdtLearningEventSource so
     *                  that screens are refreshed on the Event Dispatch Thread
     */
    public PersianLearningFacadeRmiClient(RmiConnector connector, LearningEventSource events) {
        if (connector == null || events == null) {
            throw new IllegalArgumentException("Connector and event source are required.");
        }
        this.connector = connector;
        this.events = events;
    }

    // ---------------------------------------------------------------- the adapter's two helpers

    /** One remote call that returns a value. */
    interface RemoteCall<T> {
        T call(RemotePersianLearningFacade remote) throws RemoteException, BusinessException;
    }

    /** One remote call that returns nothing. */
    interface RemoteAction {
        void run(RemotePersianLearningFacade remote) throws RemoteException, BusinessException;
    }

    <T> T call(String operation, RemoteCall<T> remoteCall) throws BusinessException {
        try {
            return remoteCall.call(connector.stub());
        } catch (RemoteException e) {
            throw new RemoteAccessException(operation, e);                      // transport failure
        }
    }

    void run(String operation, RemoteAction action) throws BusinessException {
        call(operation, remote -> {
            action.run(remote);
            return null;
        });
    }

    /** For the few local methods that declare no BusinessException (pure list operations). */
    <T> T callUnchecked(String operation, RemoteCall<T> remoteCall) {
        try {
            return call(operation, remoteCall);
        } catch (BusinessException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------- IServerConnection

    @Override
    public ServerStatusDTO getServerStatus() {
        try {
            return call("getServerStatus", RemotePersianLearningFacade::getServerStatus);
        } catch (BusinessException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @Override
    public void reconnect() throws BusinessException {
        connector.reconnect();
    }

    @Override
    public String describeServer() {
        return connector.describe();
    }

    // ---------------------------------------------------------------- OBSERVER PATTERN (local to this client)

    @Override
    public void addObserver(Observer observer) {
        events.addObserver(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        events.removeObserver(observer);
    }

    /** Same events as BusinessFacade, published only after the server confirmed the change. */
    private void publish(Kind kind, String chapterId, ExerciseType exerciseType) {
        events.publish(new LearningEvent(kind, chapterId, exerciseType));
    }

    // ---------- UC-01 ----------
    @Override
    public ChapterDTO createChapter(String title) throws BusinessException {
        ChapterDTO chapter = call("createChapter", r -> r.createChapter(title));
        publish(Kind.CHAPTER_ADDED, chapter.getId(), null);
        return chapter;
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws BusinessException {
        return call("getAllChapters", r -> r.getAllChapters());
    }

    @Override
    public ChapterDTO getChapter(String chapterId) throws BusinessException {
        return call("getChapter", r -> r.getChapter(chapterId));
    }

    @Override
    public ChapterDTO renameChapter(String chapterId, String newTitle, int expectedVersion) throws BusinessException {
        ChapterDTO chapter = call("renameChapter", r -> r.renameChapter(chapterId, newTitle, expectedVersion));
        publish(Kind.CHAPTER_RENAMED, chapterId, null);
        return chapter;
    }

    @Override
    public boolean deleteChapter(String chapterId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deleteChapter", r -> r.deleteChapter(chapterId, confirmed));
        if (deleted) {
            publish(Kind.CHAPTER_DELETED, chapterId, null);
        }
        return deleted;
    }

    // ---------- UC-02 ----------
    @Override
    public List<ComponentType> getSupportedComponents() {
        return callUnchecked("getSupportedComponents", r -> r.getSupportedComponents());
    }

    @Override
    public List<ChapterComponentDTO> getChapterStructure(String chapterId) throws BusinessException {
        return call("getChapterStructure", r -> r.getChapterStructure(chapterId));
    }

    @Override
    public List<ChapterComponentDTO> saveChapterStructure(String chapterId, List<ComponentType> orderedTypes)
            throws BusinessException {
        List<ChapterComponentDTO> saved = call("saveChapterStructure", r -> r.saveChapterStructure(chapterId, orderedTypes));
        publish(Kind.STRUCTURE_CHANGED, chapterId, null);
        return saved;
    }

    @Override
    public List<ComponentType> moveComponentUp(List<ComponentType> order, ComponentType type) {
        return callUnchecked("moveComponentUp", r -> r.moveComponentUp(order, type));
    }

    @Override
    public List<ComponentType> moveComponentDown(List<ComponentType> order, ComponentType type) {
        return callUnchecked("moveComponentDown", r -> r.moveComponentDown(order, type));
    }

    // ---------- UC-03 ----------
    @Override
    public List<ChapterComponentDTO> getComponentsForEditing(String chapterId) throws BusinessException {
        return call("getComponentsForEditing", r -> r.getComponentsForEditing(chapterId));
    }

    @Override
    public String getComponentContent(String componentId) throws BusinessException {
        return call("getComponentContent", r -> r.getComponentContent(componentId));
    }

    @Override
    public void saveComponentContent(String componentId, String text) throws BusinessException {
        run("saveComponentContent", r -> r.saveComponentContent(componentId, text));
        publish(Kind.CONTENT_CHANGED, null, null);
    }

    @Override
    public void removeComponentContent(String componentId) throws BusinessException {
        run("removeComponentContent", r -> r.removeComponentContent(componentId));
        publish(Kind.CONTENT_CHANGED, null, null);
    }

    @Override
    public List<ChapterComponentDTO> getIncompleteComponents(String chapterId) throws BusinessException {
        return call("getIncompleteComponents", r -> r.getIncompleteComponents(chapterId));
    }

    @Override
    public boolean isChapterComplete(String chapterId) throws BusinessException {
        return call("isChapterComplete", r -> r.isChapterComplete(chapterId));
    }

    // ---------- UC-04 ----------
    @Override
    public GlossaryEntryDTO addGlossaryEntry(String chapterId, String persianWord, String urduMeaning)
            throws BusinessException {
        GlossaryEntryDTO entry = call("addGlossaryEntry", r -> r.addGlossaryEntry(chapterId, persianWord, urduMeaning));
        publish(Kind.GLOSSARY_CHANGED, chapterId, null);
        return entry;
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntries(String chapterId) throws BusinessException {
        return call("getGlossaryEntries", r -> r.getGlossaryEntries(chapterId));
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntry(String entryId) throws BusinessException {
        return call("getGlossaryEntry", r -> r.getGlossaryEntry(entryId));
    }

    @Override
    public GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning, int expectedVersion)
            throws BusinessException {
        GlossaryEntryDTO entry = call("updateGlossaryEntry", r -> r.updateGlossaryEntry(entryId, persianWord, urduMeaning, expectedVersion));
        publish(Kind.GLOSSARY_CHANGED, entry.getChapterId(), null);
        return entry;
    }

    @Override
    public boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deleteGlossaryEntry", r -> r.deleteGlossaryEntry(entryId, confirmed));
        if (deleted) {
            publish(Kind.GLOSSARY_CHANGED, null, null);
        }
        return deleted;
    }

    // =================== Iteration 2 ===================

    // ---------- Iteration 2 common: exercise configuration ----------
    @Override
    public List<ExerciseType> getSupportedExerciseTypes() {
        return callUnchecked("getSupportedExerciseTypes", r -> r.getSupportedExerciseTypes());
    }

    @Override
    public List<ExerciseType> getChapterExerciseTypes(String chapterId) throws BusinessException {
        return call("getChapterExerciseTypes", r -> r.getChapterExerciseTypes(chapterId));
    }

    @Override
    public List<ExerciseType> saveChapterExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes)
            throws BusinessException {
        List<ExerciseType> saved = call("saveChapterExerciseTypes", r -> r.saveChapterExerciseTypes(chapterId, exerciseTypes));
        publish(Kind.EXERCISE_TYPES_CHANGED, chapterId, null);
        return saved;
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestions(String chapterId) throws BusinessException {
        return call("getMultipleChoiceQuestions", r -> r.getMultipleChoiceQuestions(chapterId));
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestion(String questionId) throws BusinessException {
        return call("getMultipleChoiceQuestion", r -> r.getMultipleChoiceQuestion(questionId));
    }

    @Override
    public MultipleChoiceQuestionDTO addMultipleChoiceQuestion(String chapterId, String prompt,
                                                            List<AnswerOptionDTO> options) throws BusinessException {
        MultipleChoiceQuestionDTO question =
                call("addMultipleChoiceQuestion", r -> r.addMultipleChoiceQuestion(chapterId, prompt, options));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.MULTIPLE_CHOICE);
        return question;
    }

    @Override
    public MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt,
                                                               List<AnswerOptionDTO> options, int expectedVersion) throws BusinessException {
        MultipleChoiceQuestionDTO question =
                call("updateMultipleChoiceQuestion", r -> r.updateMultipleChoiceQuestion(questionId, prompt, options, expectedVersion));
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.MULTIPLE_CHOICE);
        return question;
    }

    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deleteMultipleChoiceQuestion", r -> r.deleteMultipleChoiceQuestion(questionId, confirmed));
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.MULTIPLE_CHOICE);
        }
        return deleted;
    }

    @Override
    public void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        run("moveMultipleChoiceQuestion", r -> r.moveMultipleChoiceQuestion(chapterId, questionId, up));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.MULTIPLE_CHOICE);
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestions(String chapterId)
            throws BusinessException {
        return call("getVocabularyMatchingQuestions", r -> r.getVocabularyMatchingQuestions(chapterId));
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(String questionId) throws BusinessException {
        return call("getVocabularyMatchingQuestion", r -> r.getVocabularyMatchingQuestion(questionId));
    }

    @Override
    public VocabularyMatchingQuestionDTO addVocabularyMatchingQuestion(String chapterId, String prompt,
                                                                    List<MatchingPairDTO> pairs)
            throws BusinessException {
        VocabularyMatchingQuestionDTO question =
                call("addVocabularyMatchingQuestion", r -> r.addVocabularyMatchingQuestion(chapterId, prompt, pairs));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.VOCABULARY_MATCHING);
        return question;
    }

    @Override
    public VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt,
                                                                       List<MatchingPairDTO> pairs, int expectedVersion)
            throws BusinessException {
        VocabularyMatchingQuestionDTO question =
                call("updateVocabularyMatchingQuestion", r -> r.updateVocabularyMatchingQuestion(questionId, prompt, pairs, expectedVersion));
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.VOCABULARY_MATCHING);
        return question;
    }

    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deleteVocabularyMatchingQuestion", r -> r.deleteVocabularyMatchingQuestion(questionId, confirmed));
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.VOCABULARY_MATCHING);
        }
        return deleted;
    }

    @Override
    public void moveVocabularyMatchingQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        run("moveVocabularyMatchingQuestion", r -> r.moveVocabularyMatchingQuestion(chapterId, questionId, up));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.VOCABULARY_MATCHING);
    }

    @Override
    public List<MatchingPairDTO> getGlossaryPairsForMatching(String chapterId) throws BusinessException {
        return call("getGlossaryPairsForMatching", r -> r.getGlossaryPairsForMatching(chapterId));
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------
    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestions(String chapterId)
            throws BusinessException {
        return call("getSentenceCompletionQuestions", r -> r.getSentenceCompletionQuestions(chapterId));
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestion(String questionId) throws BusinessException {
        return call("getSentenceCompletionQuestion", r -> r.getSentenceCompletionQuestion(questionId));
    }

    @Override
    public SentenceCompletionQuestionDTO addSentenceCompletionQuestion(String chapterId, String prompt,
                                                                    String sentence, String modelCompletion,
                                                                    List<String> alternatives)
            throws BusinessException {
        SentenceCompletionQuestionDTO question = call("addSentenceCompletionQuestion", r -> r.addSentenceCompletionQuestion(
                chapterId, prompt, sentence, modelCompletion, alternatives));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.SENTENCE_COMPLETION);
        return question;
    }

    @Override
    public SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt,
                                                                       String sentence, String modelCompletion,
                                                                       List<String> alternatives, int expectedVersion)
            throws BusinessException {
        SentenceCompletionQuestionDTO question = call("updateSentenceCompletionQuestion", r -> r.updateSentenceCompletionQuestion(
                questionId, prompt, sentence, modelCompletion, alternatives, expectedVersion));
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.SENTENCE_COMPLETION);
        return question;
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deleteSentenceCompletionQuestion", r -> r.deleteSentenceCompletionQuestion(questionId, confirmed));
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.SENTENCE_COMPLETION);
        }
        return deleted;
    }

    @Override
    public void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        run("moveSentenceCompletionQuestion", r -> r.moveSentenceCompletionQuestion(chapterId, questionId, up));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.SENTENCE_COMPLETION);
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------
    @Override
    public List<TranslationQuestionDTO> getTranslationQuestions(String chapterId) throws BusinessException {
        return call("getTranslationQuestions", r -> r.getTranslationQuestions(chapterId));
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestion(String questionId) throws BusinessException {
        return call("getTranslationQuestion", r -> r.getTranslationQuestion(questionId));
    }

    @Override
    public TranslationQuestionDTO addTranslationQuestion(String chapterId, String prompt, String sourceText,
                                                      String modelTranslation, List<String> alternatives)
            throws BusinessException {
        TranslationQuestionDTO question = call("addTranslationQuestion", r -> r.addTranslationQuestion(
                chapterId, prompt, sourceText, modelTranslation, alternatives));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.TRANSLATION);
        return question;
    }

    @Override
    public TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText,
                                                         String modelTranslation, List<String> alternatives, int expectedVersion)
            throws BusinessException {
        TranslationQuestionDTO question = call("updateTranslationQuestion", r -> r.updateTranslationQuestion(
                questionId, prompt, sourceText, modelTranslation, alternatives, expectedVersion));
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.TRANSLATION);
        return question;
    }

    @Override
    public boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deleteTranslationQuestion", r -> r.deleteTranslationQuestion(questionId, confirmed));
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.TRANSLATION);
        }
        return deleted;
    }

    @Override
    public void moveTranslationQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        run("moveTranslationQuestion", r -> r.moveTranslationQuestion(chapterId, questionId, up));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.TRANSLATION);
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestions(String chapterId) throws BusinessException {
        return call("getPersianTypingQuestions", r -> r.getPersianTypingQuestions(chapterId));
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestion(String questionId) throws BusinessException {
        return call("getPersianTypingQuestion", r -> r.getPersianTypingQuestion(questionId));
    }

    @Override
    public PersianTypingQuestionDTO addPersianTypingQuestion(String chapterId, String prompt, String modelAnswer,
                                                             List<String> alternatives) throws BusinessException {
        PersianTypingQuestionDTO question =
                call("addPersianTypingQuestion", r -> r.addPersianTypingQuestion(chapterId, prompt, modelAnswer, alternatives));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.PERSIAN_TYPING);
        return question;
    }

    @Override
    public PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer,
                                                                List<String> alternatives, int expectedVersion) throws BusinessException {
        PersianTypingQuestionDTO question =
                call("updatePersianTypingQuestion", r -> r.updatePersianTypingQuestion(questionId, prompt, modelAnswer, alternatives, expectedVersion));
        publish(Kind.QUESTIONS_CHANGED, question.getChapterId(), ExerciseType.PERSIAN_TYPING);
        return question;
    }

    @Override
    public boolean deletePersianTypingQuestion(String questionId, boolean confirmed) throws BusinessException {
        boolean deleted = call("deletePersianTypingQuestion", r -> r.deletePersianTypingQuestion(questionId, confirmed));
        if (deleted) {
            publish(Kind.QUESTIONS_CHANGED, null, ExerciseType.PERSIAN_TYPING);
        }
        return deleted;
    }

    @Override
    public void movePersianTypingQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        run("movePersianTypingQuestion", r -> r.movePersianTypingQuestion(chapterId, questionId, up));
        publish(Kind.QUESTIONS_CHANGED, chapterId, ExerciseType.PERSIAN_TYPING);
    }

    // ---------- UC-10 Browse, select and read a chapter (Haroon Noor) - read only, so no events ----------
    @Override
    public List<ChapterDTO> getAvailableChapters() throws BusinessException {
        return call("getAvailableChapters", r -> r.getAvailableChapters());
    }

    @Override
    public ChapterReadingDTO openChapter(String chapterId) throws BusinessException {
        return call("openChapter", r -> r.openChapter(chapterId));
    }

    // ---------- UC-11 Attempt a chapter exercise (Wabil Rehman) ----------
    // Iteration 4: stateless - nothing is stored and no attempt is kept here, so no events.

    @Override
    public ExercisePresentationDTO startExercise(String chapterId) throws BusinessException {
        return call("startExercise", r -> r.startExercise(chapterId));
    }

    @Override
    public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws BusinessException {
        return call("submitExercise", r -> r.submitExercise(submission));
    }

    // ---------- UC-12 View results and corrective feedback (Moiz Tariq) - read only ----------
    @Override
    public ResultFeedbackDTO buildFeedback(ExerciseResultDTO result) throws BusinessException {
        return call("buildFeedback", r -> r.buildFeedback(result));
    }
}
