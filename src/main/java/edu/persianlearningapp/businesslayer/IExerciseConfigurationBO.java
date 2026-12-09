package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;

import java.util.List;

/**
 * Business operations shared by UC-05 to UC-08: which exercise types a chapter uses.
 * Small interface (Interface Segregation Principle): implemented by ExerciseConfigurationBO
 * and, through IBusinessFacade, by BusinessFacade.
 */
public interface IExerciseConfigurationBO {

    List<ExerciseType> getSupportedExerciseTypes();

    List<ExerciseType> getChapterExerciseTypes(String chapterId) throws BusinessException;

    List<ExerciseType> saveChapterExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes)
            throws BusinessException;
}
