package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Business Object for UC-09: Manage Persian-typing questions.
 *
 * Rules: an existing chapter (BR-01), a nonblank prompt and a required nonblank model Persian
 * answer (FR-PT-02, BR-02), optional alternatives that are not blank and are not duplicates of
 * each other or of the model answer AFTER normalization (FR-PT-03, FR-PT-08, BR-03). So "كتاب"
 * and "کتاب", or "سلام" and "سلام!" count as the same answer. The answers themselves are saved
 * exactly as typed. Everything is validated before saving (NFR-RL-02); ordering and deletion use
 * the shared rules of QuestionBO (FR-PT-07, BR-04, BR-05).
 */
public class PersianTypingQuestionBO extends QuestionBO implements IPersianTypingQuestionBO {

    private final ITextNormalizer normalizer;

    public PersianTypingQuestionBO(IDALFacade dal, ITextNormalizer normalizer) {
        super(dal);
        if (normalizer == null) {
            throw new IllegalArgumentException("Text normalizer is required.");
        }
        this.normalizer = normalizer;
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.PERSIAN_TYPING;
    }

    /** UC-09 step 1, FR-PT-04: the chapter's Persian-typing questions in their saved order. */
    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestions(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getPersianTypingQuestionsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the Persian-typing questions", e);
        }
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestion(String questionId) throws BusinessException {
        requireQuestionId(questionId);
        PersianTypingQuestionDTO question;
        try {
            question = dal.getPersianTypingQuestionById(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the question", e);
        }
        if (question == null) {
            throw questionNotFound();
        }
        return question;
    }

    /** FR-PT-01: adds a question at the end of the chapter's question sequence. */
    @Override
    public PersianTypingQuestionDTO addPersianTypingQuestion(String chapterId, String prompt, String modelAnswer,
                                                             List<String> alternatives) throws BusinessException {
        requireChapter(chapterId);                                   // BR-01
        requireExerciseTypeSelected(chapterId);
        String cleanPrompt = validatePrompt(prompt);                 // BR-02
        String cleanModel = validateModel(modelAnswer);              // BR-02
        List<String> cleanAlternatives = validateAlternativeAnswers(cleanModel, alternatives);   // BR-03
        PersianTypingQuestionDTO question = new PersianTypingQuestionDTO(UUID.randomUUID().toString(), chapterId,
                nextDisplayOrder(chapterId), cleanPrompt, cleanModel, cleanAlternatives);
        try {
            dal.addPersianTypingQuestion(question);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the question", e);
        }
        return question;
    }

    /** FR-PT-05: replaces the prompt, model answer and alternatives; the question keeps its place. */
    @Override
    public PersianTypingQuestionDTO updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer,
                                                                List<String> alternatives, int expectedVersion) throws BusinessException {
        String cleanPrompt = validatePrompt(prompt);
        String cleanModel = validateModel(modelAnswer);
        List<String> cleanAlternatives = validateAlternativeAnswers(cleanModel, alternatives);
        PersianTypingQuestionDTO question = getPersianTypingQuestion(questionId);
        OptimisticLock.checkLoadedVersion(question, expectedVersion, "question");   // Iteration 4
        question.setPrompt(cleanPrompt);
        question.setModelAnswer(cleanModel);
        question.setAlternativeAnswers(cleanAlternatives);
        try {
            OptimisticLock.checkSaved(dal.updatePersianTypingQuestion(question), "question");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("updating the question", e);
        }
        return question;
    }

    /**
     * FR-PT-06, BR-04, BR-05: deletes the question and all its accepted answers after confirmation.
     *
     * @return true if deleted, false if the administrator cancelled (nothing changes)
     */
    @Override
    public boolean deletePersianTypingQuestion(String questionId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getPersianTypingQuestion(questionId);   // throws if it does not exist
        try {
            return dal.deletePersianTypingQuestion(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the question", e);
        }
    }

    /** FR-PT-07: moves one question a single place up or down in the chapter's saved order. */
    @Override
    public void movePersianTypingQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        moveQuestion(chapterId, questionId, up);
    }

    /** FR-PT-02, BR-02: the model answer is required and must still contain letters after normalization. */
    private String validateModel(String modelAnswer) throws BusinessException {
        String clean = requireText(modelAnswer, "modelAnswer", MAX_ANSWER_LENGTH, "ماڈل فارسی جواب",
                "Model Persian answer");
        if (normalizer.normalize(clean).isEmpty()) {
            throw new BusinessException("modelAnswer",
                    "ماڈل جواب میں صرف علامات ہیں۔ فارسی الفاظ درج کریں۔\n"
                    + "(The model answer contains only punctuation. Enter the Persian words.)");
        }
        return clean;
    }

    /**
     * FR-PT-08, BR-03: alternatives must not be blank, and no two accepted answers (the model answer
     * included) may be the same after normalization. Returns the alternatives trimmed, in order.
     */
    private List<String> validateAlternativeAnswers(String modelAnswer, List<String> alternatives)
            throws BusinessException {
        List<String> clean = new ArrayList<String>();
        if (alternatives == null) {
            return clean;
        }
        Set<String> seen = new HashSet<String>();
        seen.add(normalizer.normalize(modelAnswer));
        for (int i = 0; i < alternatives.size(); i++) {
            String alternative = alternatives.get(i);
            String normalized = normalizer.normalize(alternative);
            if (isBlank(alternative) || normalized.isEmpty()) {
                throw new BusinessException("alternatives",
                        "متبادل جواب نمبر " + (i + 1) + " خالی ہے۔ متن درج کریں یا اسے ہٹا دیں۔\n"
                        + "(Alternative answer " + (i + 1) + " is empty. Enter text or remove it.)");
            }
            String text = alternative.trim();
            if (text.length() > MAX_ANSWER_LENGTH) {
                throw new BusinessException("alternatives",
                        "متبادل جواب نمبر " + (i + 1) + " بہت لمبا ہے۔\n(Alternative answer " + (i + 1)
                        + " must be at most " + MAX_ANSWER_LENGTH + " characters.)");
            }
            if (!seen.add(normalized)) {
                throw new BusinessException("alternatives",
                        "'" + text + "' پہلے سے موجود جواب جیسا ہے (حروف کی معمولی تبدیلی، اعراب یا علامات کے بغیر)۔\n"
                        + "(The accepted answer '" + text + "' is the same as another accepted answer after"
                        + " normalization. Each accepted answer must be different.)");
            }
            clean.add(text);
        }
        return clean;
    }
}
