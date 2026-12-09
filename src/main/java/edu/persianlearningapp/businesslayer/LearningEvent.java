package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;

/**
 * A small, unchangeable description of something that changed in the learning material:
 * what kind of change, in which chapter, and (for questions) which exercise type.
 * LearningEventSource keeps the last event so observers can read it (pull style).
 */
public final class LearningEvent {

    /** The kinds of change the business layer reports. */
    public enum Kind {
        CHAPTER_ADDED,
        CHAPTER_RENAMED,
        CHAPTER_DELETED,
        STRUCTURE_CHANGED,
        CONTENT_CHANGED,
        GLOSSARY_CHANGED,
        EXERCISE_TYPES_CHANGED,
        QUESTIONS_CHANGED
    }

    private final Kind kind;
    private final String chapterId;          // null when the chapter is not known
    private final ExerciseType exerciseType; // only for question changes

    public LearningEvent(Kind kind, String chapterId, ExerciseType exerciseType) {
        this.kind = kind;
        this.chapterId = chapterId;
        this.exerciseType = exerciseType;
    }

    public Kind getKind() {
        return kind;
    }

    public String getChapterId() {
        return chapterId;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    /** True when the event may concern the given chapter (an unknown chapter counts as "may"). */
    public boolean concernsChapter(String chapter) {
        return chapterId == null || chapterId.equals(chapter);
    }

    @Override
    public String toString() {
        return kind + (chapterId == null ? "" : " " + chapterId) + (exerciseType == null ? "" : " " + exerciseType);
    }
}
