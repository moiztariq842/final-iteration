package edu.persianlearningapp.contract;

import edu.persianlearningapp.businesslayer.BusinessException;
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

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Iteration 4 (WP-01, Moiz Tariq): the REMOTE CONTRACT - what a client may ask the server over Java RMI.
 *
 * It is the remote twin of the local IBusinessFacade, method for method. It cannot simply extend the local
 * interface: every remote method must also declare java.rmi.RemoteException (the network can fail), and a
 * method may not add a checked exception the local interface does not declare. So, as in the slides, it is a
 * PARALLEL interface: it extends Remote, every method throws RemoteException, and every type it uses
 * (DTOs, enums, BusinessException) is Serializable and lives in this shared contract JAR.
 *
 * Every method also declares BusinessException: a business rule, a validation error, an edit conflict or a
 * server fault comes back as a BusinessException (always without a server-side cause).
 *
 * Implemented on the server by PersianLearningFacadeRmiService (adapter to BusinessFacade); used on the
 * client through PersianLearningFacadeRmiClient (adapter back to IBusinessFacade). The screens see neither.
 * The local Observer methods are not here: events stay on each client (see getServerStatus for staleness).
 */
public interface RemotePersianLearningFacade extends Remote {

    // ---------- Iteration 4: connection handshake and status ----------

    /**
     * First call of every client: the client sends ContractInfo.VERSION of its contract JAR; the server logs
     * it and refuses a different version (BusinessException) so mismatched JARs fail at once, clearly.
     */
    ServerStatusDTO connect(String clientContractVersion) throws RemoteException, BusinessException;

    /** Cheap status poll: contract version and data revision (goes up after every change by any client). */
    ServerStatusDTO getServerStatus() throws RemoteException, BusinessException;

    // ---------- UC-01 Manage chapters (Moiz Tariq) ----------

    ChapterDTO createChapter(String title) throws RemoteException, BusinessException;

    List<ChapterDTO> getAllChapters() throws RemoteException, BusinessException;

    ChapterDTO getChapter(String chapterId) throws RemoteException, BusinessException;

    ChapterDTO renameChapter(String chapterId, String newTitle, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deleteChapter(String chapterId, boolean confirmed) throws RemoteException, BusinessException;

    // ---------- UC-02 Chapter structure (Wabil Rehman) ----------

    List<ComponentType> getSupportedComponents() throws RemoteException, BusinessException;

    List<ChapterComponentDTO> getChapterStructure(String chapterId) throws RemoteException, BusinessException;

    List<ChapterComponentDTO> saveChapterStructure(String chapterId, List<ComponentType> orderedTypes)
            throws RemoteException, BusinessException;

    List<ComponentType> moveComponentUp(List<ComponentType> order, ComponentType type)
            throws RemoteException, BusinessException;

    List<ComponentType> moveComponentDown(List<ComponentType> order, ComponentType type)
            throws RemoteException, BusinessException;

    // ---------- UC-03 Component content (Haroon Noor) ----------

    List<ChapterComponentDTO> getComponentsForEditing(String chapterId) throws RemoteException, BusinessException;

    String getComponentContent(String componentId) throws RemoteException, BusinessException;

    void saveComponentContent(String componentId, String text) throws RemoteException, BusinessException;

    void removeComponentContent(String componentId) throws RemoteException, BusinessException;

    List<ChapterComponentDTO> getIncompleteComponents(String chapterId) throws RemoteException, BusinessException;

    boolean isChapterComplete(String chapterId) throws RemoteException, BusinessException;

    // ---------- UC-04 Glossary (Muhammad Ahmed) ----------

    GlossaryEntryDTO addGlossaryEntry(String chapterId, String persianWord, String urduMeaning)
            throws RemoteException, BusinessException;

    List<GlossaryEntryDTO> getGlossaryEntries(String chapterId) throws RemoteException, BusinessException;

    GlossaryEntryDTO getGlossaryEntry(String entryId) throws RemoteException, BusinessException;

    GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws RemoteException, BusinessException;

    // ---------- Iteration 2 common: exercise types of a chapter ----------

    List<ExerciseType> getSupportedExerciseTypes() throws RemoteException, BusinessException;

    List<ExerciseType> getChapterExerciseTypes(String chapterId) throws RemoteException, BusinessException;

    List<ExerciseType> saveChapterExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes)
            throws RemoteException, BusinessException;

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------

    List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestions(String chapterId)
            throws RemoteException, BusinessException;

    MultipleChoiceQuestionDTO getMultipleChoiceQuestion(String questionId) throws RemoteException, BusinessException;

    MultipleChoiceQuestionDTO addMultipleChoiceQuestion(String chapterId, String prompt, List<AnswerOptionDTO> options)
            throws RemoteException, BusinessException;

    MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt, List<AnswerOptionDTO> options, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed)
            throws RemoteException, BusinessException;

    void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up)
            throws RemoteException, BusinessException;

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------

    List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestions(String chapterId)
            throws RemoteException, BusinessException;

    VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(String questionId)
            throws RemoteException, BusinessException;

    VocabularyMatchingQuestionDTO addVocabularyMatchingQuestion(String chapterId, String prompt, List<MatchingPairDTO> pairs)
            throws RemoteException, BusinessException;

    VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt, List<MatchingPairDTO> pairs, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deleteVocabularyMatchingQuestion(String questionId, boolean confirmed)
            throws RemoteException, BusinessException;

    void moveVocabularyMatchingQuestion(String chapterId, String questionId, boolean up)
            throws RemoteException, BusinessException;

    List<MatchingPairDTO> getGlossaryPairsForMatching(String chapterId) throws RemoteException, BusinessException;

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------

    List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestions(String chapterId)
            throws RemoteException, BusinessException;

    SentenceCompletionQuestionDTO getSentenceCompletionQuestion(String questionId)
            throws RemoteException, BusinessException;

    SentenceCompletionQuestionDTO addSentenceCompletionQuestion(String chapterId, String prompt, String sentence, String modelCompletion, List<String> alternatives)
            throws RemoteException, BusinessException;

    SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt, String sentence, String modelCompletion, List<String> alternatives, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed)
            throws RemoteException, BusinessException;

    void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up)
            throws RemoteException, BusinessException;

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------

    List<TranslationQuestionDTO> getTranslationQuestions(String chapterId) throws RemoteException, BusinessException;

    TranslationQuestionDTO getTranslationQuestion(String questionId) throws RemoteException, BusinessException;

    TranslationQuestionDTO addTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<String> alternatives)
            throws RemoteException, BusinessException;

    TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<String> alternatives, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws RemoteException, BusinessException;

    void moveTranslationQuestion(String chapterId, String questionId, boolean up)
            throws RemoteException, BusinessException;

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------

    List<PersianTypingQuestionDTO> getPersianTypingQuestions(String chapterId)
            throws RemoteException, BusinessException;

    PersianTypingQuestionDTO getPersianTypingQuestion(String questionId) throws RemoteException, BusinessException;

    PersianTypingQuestionDTO addPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<String> alternatives)
            throws RemoteException, BusinessException;

    PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<String> alternatives, int expectedVersion)
            throws RemoteException, BusinessException;

    boolean deletePersianTypingQuestion(String questionId, boolean confirmed)
            throws RemoteException, BusinessException;

    void movePersianTypingQuestion(String chapterId, String questionId, boolean up)
            throws RemoteException, BusinessException;

    // ---------- UC-10 Browse and read a chapter (Haroon Noor) ----------

    List<ChapterDTO> getAvailableChapters() throws RemoteException, BusinessException;

    ChapterReadingDTO openChapter(String chapterId) throws RemoteException, BusinessException;

    // ---------- UC-11 Attempt a chapter exercise - stateless part (Wabil Rehman) ----------

    ExercisePresentationDTO startExercise(String chapterId) throws RemoteException, BusinessException;

    ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws RemoteException, BusinessException;

    // ---------- UC-12 Results and feedback (Moiz Tariq) ----------

    ResultFeedbackDTO buildFeedback(ExerciseResultDTO result) throws RemoteException, BusinessException;

}
