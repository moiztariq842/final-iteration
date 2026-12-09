package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ExerciseResultDTO;

/**
 * Hand-written test stub (no Mockito) for LearnerNavigator: it only remembers the last request,
 * so a screen test can check where the screen sends the learner.
 */
class RecordingNavigator implements LearnerNavigator {

    String lastScreen;
    String lastChapterId;
    ExerciseResultDTO lastResult;

    @Override
    public void showChapterList() {
        lastScreen = "list";
    }

    @Override
    public void showChapter(String chapterId) {
        lastScreen = "chapter";
        lastChapterId = chapterId;
    }

    @Override
    public void showExercise(String chapterId) {
        lastScreen = "exercise";
        lastChapterId = chapterId;
    }

    @Override
    public void showResult(ExerciseResultDTO result) {
        lastScreen = "result";
        lastResult = result;
    }
}
