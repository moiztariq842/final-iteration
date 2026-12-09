package edu.persianlearningapp.server;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.contract.ContractInfo;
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
import java.rmi.server.RemoteServer;
import java.rmi.server.ServerNotActiveException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-02, Wabil Rehman): SERVER-SIDE ADAPTER (Adapter pattern) - makes the local BusinessFacade
 * callable over RMI.
 *
 * It implements the remote contract and forwards every call to the unchanged local IBusinessFacade
 * (the delegate). Being a UnicastRemoteObject, it is exported on a FIXED port (ServerConfig.servicePort, 1100
 * by default) so a firewall can allow it. The delegate is transient: it is server state, never sent.
 *
 * Around every call it adds what a server needs and the local facade never had:
 *   - safe errors : a BusinessException goes back WITHOUT its cause (no SQL, no stack trace, no password);
 *                   any unexpected RuntimeException is logged here and replaced by a plain "server error";
 *   - logging     : operation, client address, time taken and outcome (java.util.logging);
 *   - concurrency : RMI runs each client call on its own thread. Reads run in parallel; changes take the
 *                   write lock so two changes never interleave (for example two re-orderings of the same
 *                   chapter). Edits from stale screens are still caught by optimistic locking (versions).
 * This class is GENERATED-STYLE boilerplate on purpose: one line per remote method, no business rules.
 */
public class PersianLearningFacadeRmiService extends UnicastRemoteObject implements RemotePersianLearningFacade {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(PersianLearningFacadeRmiService.class.getName());

    private final transient IBusinessFacade delegate;
    private final transient DataRevisionTracker revisions;
    private final transient ReadWriteLock lock = new ReentrantReadWriteLock(true);
    private final long startedAt = System.currentTimeMillis();

    public PersianLearningFacadeRmiService(IBusinessFacade delegate, DataRevisionTracker revisions, int servicePort)
            throws RemoteException {
        super(servicePort);                                   // exported now, on the fixed service port
        if (delegate == null || revisions == null) {
            throw new IllegalArgumentException("Business facade and revision tracker are required.");
        }
        this.delegate = delegate;
        this.revisions = revisions;
    }

    // ---------------------------------------------------------------- one wrapper for every call

    /** The body of one remote call. */
    interface Work<T> {
        T run() throws BusinessException;
    }

    /** A remote call that returns nothing. */
    interface VoidWork {
        void run() throws BusinessException;
    }

    <T> T call(String operation, boolean changesData, Work<T> work) throws BusinessException {
        long start = System.nanoTime();
        String client = clientHost();
        java.util.concurrent.locks.Lock held = changesData ? lock.writeLock() : lock.readLock();
        held.lock();
        try {
            T result = work.run();
            LOG.fine(() -> String.format("%s from %s ok (%d ms)", operation, client, millisSince(start)));
            return result;
        } catch (BusinessException e) {
            LOG.info(String.format("%s from %s rejected [%s] (%d ms): %s", operation, client, e.getKind(),
                    millisSince(start), firstLine(e.getMessage())));
            if (e.getCause() != null) {
                LOG.log(Level.WARNING, operation + " failed on the server", e.getCause());   // details stay here
            }
            throw e.withoutCause();                                                     // safe copy only
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, operation + " from " + client + " failed unexpectedly", e);
            throw BusinessException.serverError(operation);
        } finally {
            held.unlock();
        }
    }

    void run(String operation, boolean changesData, VoidWork work) throws BusinessException {
        call(operation, changesData, () -> {
            work.run();
            return null;
        });
    }

    private static String clientHost() {
        try {
            return RemoteServer.getClientHost();
        } catch (ServerNotActiveException notInRmiCall) {
            return "local";                                   // called directly, e.g. by a unit test
        }
    }

    private static long millisSince(long start) {
        return (System.nanoTime() - start) / 1000000L;
    }

    private static String firstLine(String text) {
        if (text == null) {
            return "";
        }
        int end = text.indexOf('\n');
        String english = end < 0 ? text : text.substring(end + 1);           // the English line is the second one
        return english.length() > 160 ? english.substring(0, 160) + "..." : english;
    }

    // ---------------------------------------------------------------- handshake and status

    @Override
    public ServerStatusDTO connect(String clientContractVersion) throws BusinessException {
        String client = clientHost();
        if (!ContractInfo.VERSION.equals(clientContractVersion)) {
            LOG.warning(String.format("Client %s refused: contract %s, server has %s", client, clientContractVersion,
                    ContractInfo.VERSION));
            throw new BusinessException("contract",
                    "کلائنٹ اور سرور کے ورژن مختلف ہیں۔ دونوں کے لیے ایک ہی contract.jar استعمال کریں۔\n"
                    + "(The client uses contract version " + clientContractVersion + " but the server uses "
                    + ContractInfo.VERSION + ". Rebuild both with the same contract.jar.)",
                    BusinessException.Kind.VALIDATION, null);
        }
        LOG.info(String.format("Client %s connected (contract %s)", client, clientContractVersion));
        return getServerStatus();
    }

    @Override
    public ServerStatusDTO getServerStatus() {
        return new ServerStatusDTO(ContractInfo.VERSION, revisions.current(), startedAt);
    }

    // ---------- UC-01 Manage chapters (Moiz Tariq) ----------

    @Override
    public ChapterDTO createChapter(String title) throws BusinessException {
        return call("createChapter", true, () -> delegate.createChapter(title));
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws BusinessException {
        return call("getAllChapters", false, () -> delegate.getAllChapters());
    }

    @Override
    public ChapterDTO getChapter(String chapterId) throws BusinessException {
        return call("getChapter", false, () -> delegate.getChapter(chapterId));
    }

    @Override
    public ChapterDTO renameChapter(String chapterId, String newTitle, int expectedVersion) throws BusinessException {
        return call("renameChapter", true, () -> delegate.renameChapter(chapterId, newTitle, expectedVersion));
    }

    @Override
    public boolean deleteChapter(String chapterId, boolean confirmed) throws BusinessException {
        return call("deleteChapter", true, () -> delegate.deleteChapter(chapterId, confirmed));
    }

    // ---------- UC-02 Chapter structure (Wabil Rehman) ----------

    @Override
    public List<ComponentType> getSupportedComponents() throws BusinessException {
        return call("getSupportedComponents", false, () -> delegate.getSupportedComponents());
    }

    @Override
    public List<ChapterComponentDTO> getChapterStructure(String chapterId) throws BusinessException {
        return call("getChapterStructure", false, () -> delegate.getChapterStructure(chapterId));
    }

    @Override
    public List<ChapterComponentDTO> saveChapterStructure(String chapterId, List<ComponentType> orderedTypes)
            throws BusinessException {
        return call("saveChapterStructure", true, () -> delegate.saveChapterStructure(chapterId, orderedTypes));
    }

    @Override
    public List<ComponentType> moveComponentUp(List<ComponentType> order, ComponentType type) throws BusinessException {
        return call("moveComponentUp", false, () -> delegate.moveComponentUp(order, type));
    }

    @Override
    public List<ComponentType> moveComponentDown(List<ComponentType> order, ComponentType type)
            throws BusinessException {
        return call("moveComponentDown", false, () -> delegate.moveComponentDown(order, type));
    }

    // ---------- UC-03 Component content (Haroon Noor) ----------

    @Override
    public List<ChapterComponentDTO> getComponentsForEditing(String chapterId) throws BusinessException {
        return call("getComponentsForEditing", false, () -> delegate.getComponentsForEditing(chapterId));
    }

    @Override
    public String getComponentContent(String componentId) throws BusinessException {
        return call("getComponentContent", false, () -> delegate.getComponentContent(componentId));
    }

    @Override
    public void saveComponentContent(String componentId, String text) throws BusinessException {
        run("saveComponentContent", true, () -> delegate.saveComponentContent(componentId, text));
    }

    @Override
    public void removeComponentContent(String componentId) throws BusinessException {
        run("removeComponentContent", true, () -> delegate.removeComponentContent(componentId));
    }

    @Override
    public List<ChapterComponentDTO> getIncompleteComponents(String chapterId) throws BusinessException {
        return call("getIncompleteComponents", false, () -> delegate.getIncompleteComponents(chapterId));
    }

    @Override
    public boolean isChapterComplete(String chapterId) throws BusinessException {
        return call("isChapterComplete", false, () -> delegate.isChapterComplete(chapterId));
    }

    // ---------- UC-04 Glossary (Muhammad Ahmed) ----------

    @Override
    public GlossaryEntryDTO addGlossaryEntry(String chapterId, String persianWord, String urduMeaning)
            throws BusinessException {
        return call("addGlossaryEntry", true, () -> delegate.addGlossaryEntry(chapterId, persianWord, urduMeaning));
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntries(String chapterId) throws BusinessException {
        return call("getGlossaryEntries", false, () -> delegate.getGlossaryEntries(chapterId));
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntry(String entryId) throws BusinessException {
        return call("getGlossaryEntry", false, () -> delegate.getGlossaryEntry(entryId));
    }

    @Override
    public GlossaryEntryDTO updateGlossaryEntry(String entryId, String persianWord, String urduMeaning, int expectedVersion)
            throws BusinessException {
        return call("updateGlossaryEntry", true, () -> delegate.updateGlossaryEntry(entryId, persianWord, urduMeaning, expectedVersion));
    }

    @Override
    public boolean deleteGlossaryEntry(String entryId, boolean confirmed) throws BusinessException {
        return call("deleteGlossaryEntry", true, () -> delegate.deleteGlossaryEntry(entryId, confirmed));
    }

    // ---------- Iteration 2 common: exercise types of a chapter ----------

    @Override
    public List<ExerciseType> getSupportedExerciseTypes() throws BusinessException {
        return call("getSupportedExerciseTypes", false, () -> delegate.getSupportedExerciseTypes());
    }

    @Override
    public List<ExerciseType> getChapterExerciseTypes(String chapterId) throws BusinessException {
        return call("getChapterExerciseTypes", false, () -> delegate.getChapterExerciseTypes(chapterId));
    }

    @Override
    public List<ExerciseType> saveChapterExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes)
            throws BusinessException {
        return call("saveChapterExerciseTypes", true, () -> delegate.saveChapterExerciseTypes(chapterId, exerciseTypes));
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------

    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestions(String chapterId) throws BusinessException {
        return call("getMultipleChoiceQuestions", false, () -> delegate.getMultipleChoiceQuestions(chapterId));
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestion(String questionId) throws BusinessException {
        return call("getMultipleChoiceQuestion", false, () -> delegate.getMultipleChoiceQuestion(questionId));
    }

    @Override
    public MultipleChoiceQuestionDTO addMultipleChoiceQuestion(String chapterId, String prompt, List<AnswerOptionDTO> options)
            throws BusinessException {
        return call("addMultipleChoiceQuestion", true, () -> delegate.addMultipleChoiceQuestion(chapterId, prompt, options));
    }

    @Override
    public MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt, List<AnswerOptionDTO> options, int expectedVersion)
            throws BusinessException {
        return call("updateMultipleChoiceQuestion", true, () -> delegate.updateMultipleChoiceQuestion(questionId, prompt, options, expectedVersion));
    }

    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed) throws BusinessException {
        return call("deleteMultipleChoiceQuestion", true, () -> delegate.deleteMultipleChoiceQuestion(questionId, confirmed));
    }

    @Override
    public void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        run("moveMultipleChoiceQuestion", true, () -> delegate.moveMultipleChoiceQuestion(chapterId, questionId, up));
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------

    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestions(String chapterId)
            throws BusinessException {
        return call("getVocabularyMatchingQuestions", false, () -> delegate.getVocabularyMatchingQuestions(chapterId));
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(String questionId) throws BusinessException {
        return call("getVocabularyMatchingQuestion", false, () -> delegate.getVocabularyMatchingQuestion(questionId));
    }

    @Override
    public VocabularyMatchingQuestionDTO addVocabularyMatchingQuestion(String chapterId, String prompt, List<MatchingPairDTO> pairs)
            throws BusinessException {
        return call("addVocabularyMatchingQuestion", true, () -> delegate.addVocabularyMatchingQuestion(chapterId, prompt, pairs));
    }

    @Override
    public VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt, List<MatchingPairDTO> pairs, int expectedVersion)
            throws BusinessException {
        return call("updateVocabularyMatchingQuestion", true, () -> delegate.updateVocabularyMatchingQuestion(questionId, prompt, pairs, expectedVersion));
    }

    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId, boolean confirmed) throws BusinessException {
        return call("deleteVocabularyMatchingQuestion", true, () -> delegate.deleteVocabularyMatchingQuestion(questionId, confirmed));
    }

    @Override
    public void moveVocabularyMatchingQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        run("moveVocabularyMatchingQuestion", true, () -> delegate.moveVocabularyMatchingQuestion(chapterId, questionId, up));
    }

    @Override
    public List<MatchingPairDTO> getGlossaryPairsForMatching(String chapterId) throws BusinessException {
        return call("getGlossaryPairsForMatching", false, () -> delegate.getGlossaryPairsForMatching(chapterId));
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------

    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestions(String chapterId)
            throws BusinessException {
        return call("getSentenceCompletionQuestions", false, () -> delegate.getSentenceCompletionQuestions(chapterId));
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestion(String questionId) throws BusinessException {
        return call("getSentenceCompletionQuestion", false, () -> delegate.getSentenceCompletionQuestion(questionId));
    }

    @Override
    public SentenceCompletionQuestionDTO addSentenceCompletionQuestion(String chapterId, String prompt, String sentence, String modelCompletion, List<String> alternatives)
            throws BusinessException {
        return call("addSentenceCompletionQuestion", true, () -> delegate.addSentenceCompletionQuestion(chapterId, prompt, sentence, modelCompletion, alternatives));
    }

    @Override
    public SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt, String sentence, String modelCompletion, List<String> alternatives, int expectedVersion)
            throws BusinessException {
        return call("updateSentenceCompletionQuestion", true, () -> delegate.updateSentenceCompletionQuestion(questionId, prompt, sentence, modelCompletion, alternatives, expectedVersion));
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed) throws BusinessException {
        return call("deleteSentenceCompletionQuestion", true, () -> delegate.deleteSentenceCompletionQuestion(questionId, confirmed));
    }

    @Override
    public void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up)
            throws BusinessException {
        run("moveSentenceCompletionQuestion", true, () -> delegate.moveSentenceCompletionQuestion(chapterId, questionId, up));
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------

    @Override
    public List<TranslationQuestionDTO> getTranslationQuestions(String chapterId) throws BusinessException {
        return call("getTranslationQuestions", false, () -> delegate.getTranslationQuestions(chapterId));
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestion(String questionId) throws BusinessException {
        return call("getTranslationQuestion", false, () -> delegate.getTranslationQuestion(questionId));
    }

    @Override
    public TranslationQuestionDTO addTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<String> alternatives)
            throws BusinessException {
        return call("addTranslationQuestion", true, () -> delegate.addTranslationQuestion(chapterId, prompt, sourceText, modelTranslation, alternatives));
    }

    @Override
    public TranslationQuestionDTO updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<String> alternatives, int expectedVersion)
            throws BusinessException {
        return call("updateTranslationQuestion", true, () -> delegate.updateTranslationQuestion(questionId, prompt, sourceText, modelTranslation, alternatives, expectedVersion));
    }

    @Override
    public boolean deleteTranslationQuestion(String questionId, boolean confirmed) throws BusinessException {
        return call("deleteTranslationQuestion", true, () -> delegate.deleteTranslationQuestion(questionId, confirmed));
    }

    @Override
    public void moveTranslationQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        run("moveTranslationQuestion", true, () -> delegate.moveTranslationQuestion(chapterId, questionId, up));
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------

    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestions(String chapterId) throws BusinessException {
        return call("getPersianTypingQuestions", false, () -> delegate.getPersianTypingQuestions(chapterId));
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestion(String questionId) throws BusinessException {
        return call("getPersianTypingQuestion", false, () -> delegate.getPersianTypingQuestion(questionId));
    }

    @Override
    public PersianTypingQuestionDTO addPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<String> alternatives)
            throws BusinessException {
        return call("addPersianTypingQuestion", true, () -> delegate.addPersianTypingQuestion(chapterId, prompt, modelAnswer, alternatives));
    }

    @Override
    public PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<String> alternatives, int expectedVersion)
            throws BusinessException {
        return call("updatePersianTypingQuestion", true, () -> delegate.updatePersianTypingQuestion(questionId, prompt, modelAnswer, alternatives, expectedVersion));
    }

    @Override
    public boolean deletePersianTypingQuestion(String questionId, boolean confirmed) throws BusinessException {
        return call("deletePersianTypingQuestion", true, () -> delegate.deletePersianTypingQuestion(questionId, confirmed));
    }

    @Override
    public void movePersianTypingQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        run("movePersianTypingQuestion", true, () -> delegate.movePersianTypingQuestion(chapterId, questionId, up));
    }

    // ---------- UC-10 Browse and read a chapter (Haroon Noor) ----------

    @Override
    public List<ChapterDTO> getAvailableChapters() throws BusinessException {
        return call("getAvailableChapters", false, () -> delegate.getAvailableChapters());
    }

    @Override
    public ChapterReadingDTO openChapter(String chapterId) throws BusinessException {
        return call("openChapter", false, () -> delegate.openChapter(chapterId));
    }

    // ---------- UC-11 Attempt a chapter exercise - stateless part (Wabil Rehman) ----------

    @Override
    public ExercisePresentationDTO startExercise(String chapterId) throws BusinessException {
        return call("startExercise", false, () -> delegate.startExercise(chapterId));
    }

    @Override
    public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws BusinessException {
        return call("submitExercise", false, () -> delegate.submitExercise(submission));
    }

    // ---------- UC-12 Results and feedback (Moiz Tariq) ----------

    @Override
    public ResultFeedbackDTO buildFeedback(ExerciseResultDTO result) throws BusinessException {
        return call("buildFeedback", false, () -> delegate.buildFeedback(result));
    }
}
