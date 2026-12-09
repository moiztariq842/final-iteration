package edu.persianlearningapp.dataaccesslayer;

/**
 * FACTORY PATTERN - concrete factory that creates the MySQL version of every DAO.
 *
 * It is selected in config.properties and created by AbstractDAOFactory.getInstance().
 * This is the ONLY class that writes "new MySQL...DAO(...)".
 * All DAOs share the single DatabaseConnection (Singleton).
 */
public class MySQLDAOFactory extends AbstractDAOFactory {

    private final DatabaseConnection database = DatabaseConnection.getInstance();

    /** Public no-argument constructor, needed so AbstractDAOFactory can create it by reflection. */
    public MySQLDAOFactory() {
    }

    // ---------- Iteration 1 ----------

    @Override
    public IChapterDAO createChapterDAO() {
        return new MySQLChapterDAO(database);
    }

    @Override
    public IComponentDAO createComponentDAO() {
        return new MySQLComponentDAO(database);
    }

    @Override
    public IComponentContentDAO createComponentContentDAO() {
        return new MySQLComponentContentDAO(database);
    }

    @Override
    public IGlossaryDAO createGlossaryDAO() {
        return new MySQLGlossaryDAO(database);
    }

    // ---------- Iteration 2 common ----------

    @Override
    public IExerciseConfigurationDAO createExerciseConfigurationDAO() {
        return new MySQLExerciseConfigurationDAO(database);
    }

    @Override
    public IQuestionDAO createQuestionDAO() {
        return new MySQLQuestionDAO(database);
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------

    @Override
    public IMultipleChoiceQuestionDAO createMultipleChoiceQuestionDAO() {
        return new MySQLMultipleChoiceQuestionDAO(database);
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------

    @Override
    public IVocabularyMatchingQuestionDAO createVocabularyMatchingQuestionDAO() {
        return new MySQLVocabularyMatchingQuestionDAO(database);
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------

    @Override
    public ISentenceCompletionQuestionDAO createSentenceCompletionQuestionDAO() {
        return new MySQLSentenceCompletionQuestionDAO(database);
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------

    @Override
    public ITranslationQuestionDAO createTranslationQuestionDAO() {
        return new MySQLTranslationQuestionDAO(database);
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    @Override
    public IPersianTypingQuestionDAO createPersianTypingQuestionDAO() {
        return new MySQLPersianTypingQuestionDAO(database);
    }
}
