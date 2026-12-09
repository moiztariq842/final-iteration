package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Business Object for the exercise configuration of a chapter (shared by UC-05 to UC-08):
 * which of the four exercise types the chapter uses (FR-EX-01 to FR-EX-04).
 *
 * Any subset is allowed, including none. A type that still has questions cannot be
 * removed from the chapter, so no question is ever left under a type the chapter no
 * longer uses - its questions must be deleted first.
 */
public class ExerciseConfigurationBO implements IExerciseConfigurationBO {

    private final IDALFacade dal;

    public ExerciseConfigurationBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** FR-EX-01: the exercise types supported in this iteration. */
    @Override
    public List<ExerciseType> getSupportedExerciseTypes() {
        return Collections.unmodifiableList(Arrays.asList(ExerciseType.values()));
    }

    /** The exercise types selected for the chapter. */
    @Override
    public List<ExerciseType> getChapterExerciseTypes(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getExerciseTypesByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the exercise types", e);
        }
    }

    /**
     * FR-EX-02, FR-EX-03: saves which exercise types the chapter uses.
     * Validated completely before saving, so a rejected selection keeps the old one.
     */
    @Override
    public List<ExerciseType> saveChapterExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes)
            throws BusinessException {
        requireChapter(chapterId);
        if (exerciseTypes == null) {
            throw new BusinessException("exerciseType",
                    "مشق کی اقسام کی فہرست موجود نہیں۔ (The list of exercise types is missing.)");
        }
        Set<ExerciseType> chosen = EnumSet.noneOf(ExerciseType.class);
        for (ExerciseType type : exerciseTypes) {
            if (type == null) {
                throw new BusinessException("exerciseType",
                        "فہرست میں ایک خالی قسم ہے۔ (The list contains an empty exercise type.)");
            }
            if (!chosen.add(type)) {
                throw new BusinessException("exerciseType",
                        "'" + type.getUrduLabel() + "' ایک سے زیادہ بار منتخب ہے۔\n"
                        + "(" + type.getEnglishLabel() + " is selected more than once.)");
            }
        }

        try {
            List<QuestionDTO> questions = dal.getQuestionsByChapter(chapterId);
            for (ExerciseType selectedBefore : dal.getExerciseTypesByChapter(chapterId)) {
                int count = countQuestions(questions, selectedBefore);
                if (!chosen.contains(selectedBefore) && count > 0) {
                    throw new BusinessException("exerciseType",
                            "'" + selectedBefore.getUrduLabel() + "' میں ابھی " + count + " سوال موجود ہیں۔"
                            + " اس قسم کو ہٹانے سے پہلے انہیں حذف کریں۔\n(" + selectedBefore.getEnglishLabel()
                            + " still has " + count + " question(s). Delete them before removing this exercise type.)");
                }
            }
            List<ExerciseType> sorted = new ArrayList<ExerciseType>(chosen); // EnumSet keeps the enum order
            dal.saveExerciseTypes(chapterId, sorted);
            return sorted;
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the exercise types", e);
        }
    }

    private static int countQuestions(List<QuestionDTO> questions, ExerciseType type) {
        int count = 0;
        for (QuestionDTO question : questions) {
            if (question.getExerciseType() == type) {
                count++;
            }
        }
        return count;
    }

    private void requireChapter(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter",
                    "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        try {
            if (dal.getChapterById(chapterId) == null) {
                throw new BusinessException("chapter",
                        "یہ باب موجود نہیں ہے۔ (This chapter does not exist.)");
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("checking the chapter", e);
        }
    }
}
