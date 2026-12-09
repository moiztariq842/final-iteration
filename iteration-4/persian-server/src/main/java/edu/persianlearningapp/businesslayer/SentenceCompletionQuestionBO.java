package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Business Object for UC-07: Manage sentence-completion questions.
 *
 * Rules: nonblank prompt and incomplete sentence (FR-SC-01); the sentence marks the missing
 * text with exactly one blank marker "___" (FR-SC-02, BR-07); a required model completion
 * (FR-SC-03); optional alternatives that are not blank and not duplicated (FR-SC-04,
 * FR-SC-06, BR-09). The model completion is always kept among the accepted answers (BR-10).
 */
public class SentenceCompletionQuestionBO extends QuestionBO implements ISentenceCompletionQuestionBO {

    /** What the administrator types where the missing text goes (three or more underscores). */
    public static final String BLANK_MARKER = "___";
    private static final Pattern BLANK_PATTERN = Pattern.compile("_{3,}");

    public SentenceCompletionQuestionBO(IDALFacade dal) {
        super(dal);
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.SENTENCE_COMPLETION;
    }

    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestions(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getSentenceCompletionQuestionsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the sentence-completion questions", e);
        }
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestion(String questionId) throws BusinessException {
        requireQuestionId(questionId);
        SentenceCompletionQuestionDTO question;
        try {
            question = dal.getSentenceCompletionQuestionById(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the question", e);
        }
        if (question == null) {
            throw questionNotFound();
        }
        return question;
    }

    @Override
    public SentenceCompletionQuestionDTO addSentenceCompletionQuestion(String chapterId, String prompt, String sentence,
                                                  String modelCompletion, List<String> alternatives)
            throws BusinessException {
        requireChapter(chapterId);
        requireExerciseTypeSelected(chapterId);
        String cleanPrompt = validatePrompt(prompt);
        String cleanSentence = validateSentence(sentence);
        String cleanModel = validateModel(modelCompletion);
        List<String> cleanAlternatives = validateAlternatives(cleanModel, alternatives, "تکمیل", "completion");

        SentenceCompletionQuestionDTO question = new SentenceCompletionQuestionDTO(UUID.randomUUID().toString(),
                chapterId, nextDisplayOrder(chapterId), cleanPrompt, cleanSentence, cleanModel, cleanAlternatives);
        try {
            dal.addSentenceCompletionQuestion(question);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the question", e);
        }
        return question;
    }

    /** FR-EX-07, FR-SC-05: replaces the sentence, model completion and alternatives (in list order). */
    @Override
    public SentenceCompletionQuestionDTO updateSentenceCompletionQuestion(String questionId, String prompt, String sentence,
                                                     String modelCompletion, List<String> alternatives, int expectedVersion)
            throws BusinessException {
        String cleanPrompt = validatePrompt(prompt);
        String cleanSentence = validateSentence(sentence);
        String cleanModel = validateModel(modelCompletion);
        List<String> cleanAlternatives = validateAlternatives(cleanModel, alternatives, "تکمیل", "completion");

        SentenceCompletionQuestionDTO question = getSentenceCompletionQuestion(questionId);

        OptimisticLock.checkLoadedVersion(question, expectedVersion, "question");   // Iteration 4
        question.setPrompt(cleanPrompt);
        question.setSentence(cleanSentence);
        question.setModelCompletion(cleanModel);
        question.setAlternativeCompletions(cleanAlternatives);
        try {
            OptimisticLock.checkSaved(dal.updateSentenceCompletionQuestion(question), "question");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("updating the question", e);
        }
        return question;
    }

    /** @return true if deleted, false if the administrator cancelled (nothing changes) */
    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getSentenceCompletionQuestion(questionId);
        try {
            return dal.deleteSentenceCompletionQuestion(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the question", e);
        }
    }

    /** FR-SC-01, FR-SC-02: nonblank sentence with exactly one blank marker. */
    private String validateSentence(String sentence) throws BusinessException {
        String clean = requireText(sentence, "sentence", MAX_BODY_LENGTH, "نامکمل جملہ", "Incomplete sentence");
        int blanks = 0;
        Matcher matcher = BLANK_PATTERN.matcher(clean);
        while (matcher.find()) {
            blanks++;
        }
        if (blanks == 0) {
            throw new BusinessException("sentence",
                    "جملے میں خالی جگہ کی نشان دہی نہیں کی گئی۔ گم شدہ لفظ کی جگہ " + BLANK_MARKER + " لکھیں۔\n"
                    + "(The sentence does not show where the missing text goes. Type " + BLANK_MARKER
                    + " in place of the missing word.)");
        }
        if (blanks > 1) {
            throw new BusinessException("sentence",
                    "جملے میں صرف ایک خالی جگہ (" + BLANK_MARKER + ") ہو سکتی ہے۔\n"
                    + "(The sentence can contain only one blank (" + BLANK_MARKER + ").)");
        }
        return clean;
    }

    /** FR-SC-03: the required model completion. */
    private static String validateModel(String modelCompletion) throws BusinessException {
        return requireText(modelCompletion, "modelCompletion", MAX_ANSWER_LENGTH,
                "ماڈل جواب (درست تکمیل)", "Model completion");
    }

    /** FR-EX-11: moves one question a single place up or down, using the shared ordering rules of QuestionBO. */
    @Override
    public void moveSentenceCompletionQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        moveQuestion(chapterId, questionId, up);
    }
}
