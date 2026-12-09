package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Business Object for UC-05: Manage multiple-choice questions.
 *
 * Rules: nonblank prompt (FR-MC-01), at least two distinct nonblank options (FR-MC-02),
 * exactly one correct option (FR-MC-03, BR-05). The "correct" mark is part of each option,
 * so re-ordering or editing options never silently moves it (FR-MC-05).
 * Everything is validated before saving, so an invalid edit keeps the last valid version (BR-15).
 */
public class MultipleChoiceQuestionBO extends QuestionBO implements IMultipleChoiceQuestionBO {

    public static final int MIN_OPTIONS = 2;

    public MultipleChoiceQuestionBO(IDALFacade dal) {
        super(dal);
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.MULTIPLE_CHOICE;
    }

    /** UC-05 step 1: the chapter's multiple-choice questions in their saved order. */
    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestions(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getMultipleChoiceQuestionsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the multiple-choice questions", e);
        }
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestion(String questionId) throws BusinessException {
        requireQuestionId(questionId);
        MultipleChoiceQuestionDTO question;
        try {
            question = dal.getMultipleChoiceQuestionById(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the question", e);
        }
        if (question == null) {
            throw questionNotFound();
        }
        return question;
    }

    /** FR-EX-05: adds a question at the end of the chapter's question sequence. */
    @Override
    public MultipleChoiceQuestionDTO addMultipleChoiceQuestion(String chapterId, String prompt, List<AnswerOptionDTO> options)
            throws BusinessException {
        requireChapter(chapterId);
        requireExerciseTypeSelected(chapterId);
        String cleanPrompt = validatePrompt(prompt);
        List<AnswerOptionDTO> cleanOptions = validateOptions(options);

        MultipleChoiceQuestionDTO question = new MultipleChoiceQuestionDTO(UUID.randomUUID().toString(), chapterId,
                nextDisplayOrder(chapterId), cleanPrompt, cleanOptions);
        try {
            dal.addMultipleChoiceQuestion(question);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the question", e);
        }
        return question;
    }

    /** FR-EX-07: replaces the prompt and the options. The question keeps its place in the order. */
    @Override
    public MultipleChoiceQuestionDTO updateMultipleChoiceQuestion(String questionId, String prompt, List<AnswerOptionDTO> options, int expectedVersion)
            throws BusinessException {
        String cleanPrompt = validatePrompt(prompt);
        List<AnswerOptionDTO> cleanOptions = validateOptions(options);
        MultipleChoiceQuestionDTO question = getMultipleChoiceQuestion(questionId);
        OptimisticLock.checkLoadedVersion(question, expectedVersion, "question");   // Iteration 4
        question.setPrompt(cleanPrompt);
        question.setOptions(cleanOptions);
        try {
            OptimisticLock.checkSaved(dal.updateMultipleChoiceQuestion(question), "question");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("updating the question", e);
        }
        return question;
    }

    /**
     * FR-EX-08, BR-11, BR-12: deletes the question and its options after confirmation.
     *
     * @return true if deleted, false if the administrator cancelled (nothing changes)
     */
    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getMultipleChoiceQuestion(questionId); // throws if it does not exist
        try {
            return dal.deleteMultipleChoiceQuestion(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the question", e);
        }
    }

    /** FR-MC-02, FR-MC-03, BR-05. Returns clean copies; new options get an id. */
    private List<AnswerOptionDTO> validateOptions(List<AnswerOptionDTO> options) throws BusinessException {
        if (options == null || options.size() < MIN_OPTIONS) {
            throw new BusinessException("options",
                    "کم از کم دو جواب (آپشن) درج کریں۔\n(Enter at least two answer options.)");
        }
        List<AnswerOptionDTO> clean = new ArrayList<AnswerOptionDTO>();
        Set<String> seen = new HashSet<String>();
        int correctCount = 0;
        for (int i = 0; i < options.size(); i++) {
            AnswerOptionDTO option = options.get(i);
            if (option == null || isBlank(option.getText())) {
                throw new BusinessException("options",
                        "آپشن نمبر " + (i + 1) + " خالی ہے۔ اس کا متن درج کریں یا اسے ہٹا دیں۔\n"
                        + "(Option " + (i + 1) + " is empty. Enter its text or remove it.)");
            }
            String text = option.getText().trim();
            if (text.length() > MAX_ITEM_LENGTH) {
                throw new BusinessException("options",
                        "آپشن نمبر " + (i + 1) + " بہت لمبا ہے۔\n(Option " + (i + 1)
                        + " must be at most " + MAX_ITEM_LENGTH + " characters.)");
            }
            if (!seen.add(key(text))) {
                throw new BusinessException("options",
                        "آپشن '" + text + "' ایک سے زیادہ بار درج ہے۔ تمام آپشن مختلف ہونے چاہئیں۔\n"
                        + "(The option '" + text + "' is entered more than once. All options must be different.)");
            }
            if (option.isCorrect()) {
                correctCount++;
            }
            String id = isBlank(option.getId()) ? UUID.randomUUID().toString() : option.getId();
            clean.add(new AnswerOptionDTO(id, text, option.isCorrect()));
        }
        if (correctCount == 0) {
            throw new BusinessException("correctOption",
                    "درست جواب منتخب نہیں کیا گیا۔ ایک آپشن کو درست نشان زد کریں۔\n"
                    + "(No correct answer is selected. Mark exactly one option as correct.)");
        }
        if (correctCount > 1) {
            throw new BusinessException("correctOption",
                    "صرف ایک آپشن درست ہو سکتا ہے۔\n"
                    + "(Only one option can be correct. Remove the extra correct marks.)");
        }
        return clean;
    }

    /** FR-EX-11: moves one question a single place up or down, using the shared ordering rules of QuestionBO. */
    @Override
    public void moveMultipleChoiceQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        moveQuestion(chapterId, questionId, up);
    }
}
