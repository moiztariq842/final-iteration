package edu.persianlearningapp.dataaccesslayer;

/**
 * FACTORY PATTERN - Abstract Factory for DAOs.
 *
 * The rest of the program asks this factory for DAOs and never writes
 * "new MySQLChapterDAO()" itself. To switch the database (or to use test stubs)
 * we only give the program a different factory - no other class changes.
 *
 *   Production : MySQLDAOFactory  -> MySQL DAOs
 *   Unit tests : StubDAOFactory   -> in-memory stub DAOs (no database needed, NFR-MT-03)
 */
public interface IDAOFactory {

    // ---------- Iteration 1 ----------

    IChapterDAO createChapterDAO();

    IComponentDAO createComponentDAO();

    IComponentContentDAO createComponentContentDAO();

    IGlossaryDAO createGlossaryDAO();

    // ---------- Iteration 2 common ----------

    IExerciseConfigurationDAO createExerciseConfigurationDAO();

    IQuestionDAO createQuestionDAO();

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------

    IMultipleChoiceQuestionDAO createMultipleChoiceQuestionDAO();

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------

    IVocabularyMatchingQuestionDAO createVocabularyMatchingQuestionDAO();

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------

    ISentenceCompletionQuestionDAO createSentenceCompletionQuestionDAO();

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------

    ITranslationQuestionDAO createTranslationQuestionDAO();

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    IPersianTypingQuestionDAO createPersianTypingQuestionDAO();
}
