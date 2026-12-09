package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Abstract base class for the four question BOs (UC-05 to UC-08).
 *
 * It holds the rules every question type shares, so they are written once:
 *   - a question belongs to an existing chapter (BR-01) and to an exercise type the
 *     chapter uses (FR-EX-02, BR-02);
 *   - the prompt is not blank (BR-03);
 *   - the questions of a chapter form one saved sequence with unique positions
 *     (FR-EX-11, BR-04) - reorderQuestions() and moveQuestion();
 *   - accepted alternatives are not blank or duplicated (BR-09, BR-10).
 *
 * Each subclass adds only the rules of its own exercise type, so changing one type
 * never requires changing another (NFR-MT-02, Open/Closed Principle).
 */
public abstract class QuestionBO {

    public static final int MAX_PROMPT_LENGTH = 1000;
    public static final int MAX_BODY_LENGTH = 2000;    // incomplete sentence / source text
    public static final int MAX_ITEM_LENGTH = 500;     // option, pair item
    public static final int MAX_ANSWER_LENGTH = 1000;  // model answer, alternative

    protected final IDALFacade dal;

    protected QuestionBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** The exercise type managed by this BO. */
    public abstract ExerciseType getExerciseType();

    // ---------------------------------------------------------------- ordering

    /** The common data of this type's questions in the chapter, in their saved order. */
    public List<QuestionDTO> getQuestionSequence(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        List<QuestionDTO> result = new ArrayList<QuestionDTO>();
        try {
            for (QuestionDTO question : dal.getQuestionsByChapter(chapterId)) {
                if (question.getExerciseType() == getExerciseType()) {
                    result.add(question);
                }
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the questions", e);
        }
        return result;
    }

    /**
     * FR-EX-11, BR-04: saves a new order for this type's questions in the chapter.
     * The questions keep the same set of positions; only who holds which position changes,
     * so positions stay unique in the chapter and other exercise types are not moved.
     *
     * @param orderedQuestionIds every question id of this type in the chapter, each once, in the new order
     */
    public List<QuestionDTO> reorderQuestions(String chapterId, List<String> orderedQuestionIds)
            throws BusinessException {
        List<QuestionDTO> current = getQuestionSequence(chapterId);
        if (orderedQuestionIds == null || orderedQuestionIds.size() != current.size()) {
            throw invalidOrder();
        }
        Map<String, QuestionDTO> byId = new HashMap<String, QuestionDTO>();
        List<Integer> positions = new ArrayList<Integer>();
        for (QuestionDTO question : current) {
            byId.put(question.getId(), question);
            positions.add(question.getDisplayOrder());
        }
        Collections.sort(positions);

        Set<String> seen = new HashSet<String>();
        List<QuestionDTO> reordered = new ArrayList<QuestionDTO>();
        for (int i = 0; i < orderedQuestionIds.size(); i++) {
            String id = orderedQuestionIds.get(i);
            if (id == null || !byId.containsKey(id) || !seen.add(id)) {
                throw invalidOrder();
            }
            QuestionDTO question = byId.get(id);
            question.setDisplayOrder(positions.get(i));
            reordered.add(question);
        }
        try {
            dal.updateQuestionOrders(reordered);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the question order", e);
        }
        return reordered;
    }

    /** Moves one question a single place up or down; at the top/bottom nothing changes. */
    public List<QuestionDTO> moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        List<QuestionDTO> current = getQuestionSequence(chapterId);
        List<String> ids = new ArrayList<String>();
        for (QuestionDTO question : current) {
            ids.add(question.getId());
        }
        int index = ids.indexOf(questionId);
        if (index < 0) {
            throw questionNotFound();
        }
        int target = up ? index - 1 : index + 1;
        if (target < 0 || target >= ids.size()) {
            return current;
        }
        Collections.swap(ids, index, target);
        return reorderQuestions(chapterId, ids);
    }

    // ---------------------------------------------------------------- shared checks

    /** BR-01: a question needs an existing parent chapter. */
    protected void requireChapter(String chapterId) throws BusinessException {
        if (isBlank(chapterId)) {
            throw new BusinessException("chapter",
                    "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        try {
            if (dal.getChapterById(chapterId) == null) {
                throw new BusinessException("chapter",
                        "یہ باب موجود نہیں ہے۔ براہ کرم درست باب منتخب کریں۔\n"
                        + "(This chapter does not exist. Please select a valid chapter.)");
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("checking the chapter", e);
        }
    }

    /** FR-EX-02, BR-02: questions can only be added for an exercise type the chapter uses. */
    protected void requireExerciseTypeSelected(String chapterId) throws BusinessException {
        try {
            if (!dal.getExerciseTypesByChapter(chapterId).contains(getExerciseType())) {
                throw new BusinessException("exerciseType",
                        "اس باب کے لیے '" + getExerciseType().getUrduLabel() + "' منتخب نہیں ہے۔"
                        + " پہلے مشق کی قسم منتخب کریں۔\n(" + getExerciseType().getEnglishLabel()
                        + " is not selected for this chapter. Select this exercise type first.)");
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("checking the chapter's exercise types", e);
        }
    }

    /** BR-04: the next free position at the end of the chapter's question sequence (all types). */
    protected int nextDisplayOrder(String chapterId) throws BusinessException {
        int highest = 0;
        try {
            for (QuestionDTO question : dal.getQuestionsByChapter(chapterId)) {
                highest = Math.max(highest, question.getDisplayOrder());
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the questions", e);
        }
        return highest + 1;
    }

    /** BR-03: the prompt must not be blank. */
    protected static String validatePrompt(String prompt) throws BusinessException {
        return requireText(prompt, "prompt", MAX_PROMPT_LENGTH, "سوال کی ہدایت", "Question prompt");
    }

    /** Checks that a text is not blank and not too long; returns it without outer spaces. */
    protected static String requireText(String value, String field, int maxLength,
                                        String urduName, String englishName) throws BusinessException {
        if (isBlank(value)) {
            throw new BusinessException(field,
                    urduName + " خالی نہیں ہو سکتا۔ براہ کرم اسے درج کریں۔\n"
                    + "(" + englishName + " must not be empty. Please enter it.)");
        }
        String clean = value.trim();
        if (clean.length() > maxLength) {
            throw new BusinessException(field,
                    urduName + " بہت لمبا ہے۔\n(" + englishName + " must be at most " + maxLength + " characters.)");
        }
        return clean;
    }

    /**
     * BR-09, BR-10: alternatives must not be blank, and no accepted answer may appear twice
     * (the model answer counts too). Returns the alternatives without outer spaces, in order.
     */
    protected static List<String> validateAlternatives(String modelAnswer, List<String> alternatives,
                                                       String urduName, String englishName)
            throws BusinessException {
        List<String> clean = new ArrayList<String>();
        if (alternatives == null) {
            return clean;
        }
        Set<String> seen = new HashSet<String>();
        seen.add(key(modelAnswer));
        for (int i = 0; i < alternatives.size(); i++) {
            String alternative = alternatives.get(i);
            if (isBlank(alternative)) {
                throw new BusinessException("alternatives",
                        "متبادل " + urduName + " نمبر " + (i + 1) + " خالی ہے۔ متن درج کریں یا اسے ہٹا دیں۔\n"
                        + "(Alternative " + englishName + " " + (i + 1) + " is empty. Enter text or remove it.)");
            }
            String text = alternative.trim();
            if (text.length() > MAX_ANSWER_LENGTH) {
                throw new BusinessException("alternatives",
                        "متبادل " + urduName + " نمبر " + (i + 1) + " بہت لمبا ہے۔\n(Alternative " + englishName
                        + " " + (i + 1) + " must be at most " + MAX_ANSWER_LENGTH + " characters.)");
            }
            if (!seen.add(key(text))) {
                throw new BusinessException("alternatives",
                        "'" + text + "' ایک سے زیادہ بار درج ہے۔ ہر قابلِ قبول جواب مختلف ہونا چاہیے۔\n"
                        + "(The accepted " + englishName + " '" + text + "' is entered more than once."
                        + " Each accepted answer must be different.)");
            }
            clean.add(text);
        }
        return clean;
    }

    /** Text used to find duplicates: no outer spaces, single inner spaces, upper/lower case ignored. */
    protected static String key(String text) {
        return text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    protected static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    protected static void requireQuestionId(String questionId) throws BusinessException {
        if (isBlank(questionId)) {
            throw new BusinessException("question",
                    "براہ کرم ایک سوال منتخب کریں۔ (Please select a question.)");
        }
    }

    protected static BusinessException questionNotFound() {
        return new BusinessException("question",
                "یہ سوال موجود نہیں ہے۔ ممکن ہے یہ حذف ہو چکا ہو۔\n"
                + "(This question does not exist. It may have been deleted.)");
    }

    private static BusinessException invalidOrder() {
        return new BusinessException("order",
                "سوالات کی ترتیب درست نہیں: ہر سوال ایک ہی بار ہونا چاہیے۔\n"
                + "(The question order is invalid: every question of this type must appear exactly once.)");
    }
}
