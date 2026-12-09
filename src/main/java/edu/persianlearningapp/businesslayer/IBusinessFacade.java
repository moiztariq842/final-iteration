package edu.persianlearningapp.businesslayer;

/**
 * FACADE CONTROLLER - the single entry point from the Presentation layer into the Business layer.
 *
 * Like IDALFacade in the data layer, it EXTENDS the small interface of every business object,
 * so it exposes all their operations through one interface (Facade pattern), while each
 * screen can depend on just the small interface it needs (Interface Segregation Principle).
 * The UI never creates a BO, a DAO or a database connection.
 */
public interface IBusinessFacade extends
        // ---------- Iteration 1 ----------
        IChapterBO, IStructureBO, IContentBO, IGlossaryBO,
        // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
        IMultipleChoiceQuestionBO,
        // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
        IVocabularyMatchingQuestionBO,
        // ---------- UC-07 Sentence completion (Haroon Noor) ----------
        ISentenceCompletionQuestionBO,
        // ---------- UC-08 Translation (Muhammad Ahmed) ----------
        ITranslationQuestionBO,
        // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
        IPersianTypingQuestionBO,
        // ---------- UC-10 Browse, select and read a chapter (Haroon Noor) ----------
        ILearnerChapterBO,
        // ---------- UC-11 Attempt a chapter exercise (Wabil Rehman) ----------
        IExerciseAttemptBO,
        // ---------- UC-12 View results and corrective feedback (Moiz Tariq) ----------
        IResultFeedbackBO,
        // ---------- Iteration 2 common ----------
        IExerciseConfigurationBO {

    // ---------- Facade-specific: OBSERVER PATTERN ----------

    /** Registers a screen that wants to hear about every change (it is told after each successful change). */
    void addObserver(Observer observer);

    void removeObserver(Observer observer);
}
