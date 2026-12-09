package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ExerciseResultDTO;

/**
 * The learner's way through the application (Iteration 3):
 *
 *   chapter list (UC-10) -> read a chapter (UC-10) -> attempt its exercise (UC-11) -> results (UC-12)
 *
 * Every learner screen moves on by calling this interface instead of knowing the other screens
 * (Dependency Inversion, low coupling). LearnerUI implements it; tests use a small recording stub.
 */
public interface LearnerNavigator {

    void showChapterList();

    void showChapter(String chapterId);

    void showExercise(String chapterId);

    void showResult(ExerciseResultDTO result);
}
