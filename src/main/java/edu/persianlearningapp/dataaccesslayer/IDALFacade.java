package edu.persianlearningapp.dataaccesslayer;

/**
 * FACADE PATTERN (data side) - the single entry point into the Data Access Layer.
 *
 * It extends every DAO interface, so it exposes all their methods through one interface.
 * Business objects (BOs) depend ONLY on IDALFacade - never on a single DAO,
 * the factory, or a JDBC connection.
 */
public interface IDALFacade extends
        // ---------- Iteration 1 ----------
        IChapterDAO, IComponentDAO, IComponentContentDAO, IGlossaryDAO,
        // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
        IMultipleChoiceQuestionDAO,
        // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
        IVocabularyMatchingQuestionDAO,
        // ---------- UC-07 Sentence completion (Haroon Noor) ----------
        ISentenceCompletionQuestionDAO,
        // ---------- UC-08 Translation (Muhammad Ahmed) ----------
        ITranslationQuestionDAO,
        // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
        IPersianTypingQuestionDAO,
        // ---------- Iteration 2 common ----------
        IExerciseConfigurationDAO, IQuestionDAO {
    // Facade-specific methods can be added here if they are ever needed.
}
