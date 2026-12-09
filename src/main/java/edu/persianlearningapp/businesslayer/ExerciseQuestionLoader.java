package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Loads the exercise of a chapter: the complete questions (with their options, pairs or accepted
 * answers) of only the exercise types the chapter is configured to use (FR-EA-01), in the
 * administrator's saved order (FR-EA-02). Every question belongs to the chapter (BR-07).
 *
 * Shared by UC-10 (to tell the learner whether the chapter has an exercise, FR-LC-06) and UC-11
 * (to start the attempt), so both see exactly the same questions. It only reads data (BR-12).
 */
public class ExerciseQuestionLoader {

    private final IDALFacade dal;

    public ExerciseQuestionLoader(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** The chapter's configured questions in their saved order (empty when there are none). */
    public List<QuestionDTO> loadConfiguredQuestions(String chapterId) throws DALException {
        List<ExerciseType> types = dal.getExerciseTypesByChapter(chapterId);
        List<QuestionDTO> questions = new ArrayList<QuestionDTO>();
        if (types.contains(ExerciseType.MULTIPLE_CHOICE)) {
            questions.addAll(dal.getMultipleChoiceQuestionsByChapter(chapterId));
        }
        if (types.contains(ExerciseType.VOCABULARY_MATCHING)) {
            questions.addAll(dal.getVocabularyMatchingQuestionsByChapter(chapterId));
        }
        if (types.contains(ExerciseType.SENTENCE_COMPLETION)) {
            questions.addAll(dal.getSentenceCompletionQuestionsByChapter(chapterId));
        }
        if (types.contains(ExerciseType.TRANSLATION)) {
            questions.addAll(dal.getTranslationQuestionsByChapter(chapterId));
        }
        if (types.contains(ExerciseType.PERSIAN_TYPING)) {
            questions.addAll(dal.getPersianTypingQuestionsByChapter(chapterId));
        }
        Collections.sort(questions, new Comparator<QuestionDTO>() {
            @Override
            public int compare(QuestionDTO a, QuestionDTO b) {
                return Integer.compare(a.getDisplayOrder(), b.getDisplayOrder());
            }
        });
        return questions;
    }
}
