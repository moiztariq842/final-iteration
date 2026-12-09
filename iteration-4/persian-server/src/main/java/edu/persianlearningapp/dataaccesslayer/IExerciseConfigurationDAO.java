package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import java.util.List;

/**
 * DAO interface for a chapter's exercise configuration: which exercise types the
 * chapter uses (FR-EX-02, SRS 6.1).
 */
public interface IExerciseConfigurationDAO {

    /** The exercise types selected for the chapter (empty list if none). */
    List<ExerciseType> getExerciseTypesByChapter(String chapterId) throws DALException;

    /** Replaces the chapter's selected exercise types with the given list. */
    void saveExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes) throws DALException;

    void deleteExerciseTypesByChapter(String chapterId) throws DALException;
}
