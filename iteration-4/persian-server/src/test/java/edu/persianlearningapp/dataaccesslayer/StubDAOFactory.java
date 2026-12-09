package edu.persianlearningapp.dataaccesslayer;

/**
 * FACTORY PATTERN in tests: a concrete factory, like MySQLDAOFactory, that creates
 * in-memory stub DAOs instead of MySQL DAOs. With it the business objects are tested
 * with no database (NFR-MT-03). The stubs are public fields so a test can look inside them.
 *
 * createDALFacade() wires the stubs into a real DALFacade, the same way App.main does
 * with the MySQL DAOs.
 */
public class StubDAOFactory extends AbstractDAOFactory {

    public final StubChapterDAO chapterDAO = new StubChapterDAO();
    public final StubComponentDAO componentDAO = new StubComponentDAO();
    public final StubComponentContentDAO contentDAO = new StubComponentContentDAO();
    public final StubGlossaryDAO glossaryDAO = new StubGlossaryDAO();
    // Iteration 2: one in-memory store serves every question DAO interface
    public final StubExerciseConfigurationDAO exerciseConfigurationDAO = new StubExerciseConfigurationDAO();
    public final StubQuestionDAO questionDAO = new StubQuestionDAO();

    // ---------- Iteration 1 ----------

    @Override
    public IChapterDAO createChapterDAO() {
        return chapterDAO;
    }

    @Override
    public IComponentDAO createComponentDAO() {
        return componentDAO;
    }

    @Override
    public IComponentContentDAO createComponentContentDAO() {
        return contentDAO;
    }

    @Override
    public IGlossaryDAO createGlossaryDAO() {
        return glossaryDAO;
    }

    // ---------- Iteration 2 common ----------

    @Override
    public IExerciseConfigurationDAO createExerciseConfigurationDAO() {
        return exerciseConfigurationDAO;
    }

    @Override
    public IQuestionDAO createQuestionDAO() {
        return questionDAO;
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------

    @Override
    public IMultipleChoiceQuestionDAO createMultipleChoiceQuestionDAO() {
        return questionDAO;
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------

    @Override
    public IVocabularyMatchingQuestionDAO createVocabularyMatchingQuestionDAO() {
        return questionDAO;
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------

    @Override
    public ISentenceCompletionQuestionDAO createSentenceCompletionQuestionDAO() {
        return questionDAO;
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------

    @Override
    public ITranslationQuestionDAO createTranslationQuestionDAO() {
        return questionDAO;
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    @Override
    public IPersianTypingQuestionDAO createPersianTypingQuestionDAO() {
        return questionDAO;
    }

    /** A real DALFacade that uses this factory's stub DAOs (same wiring as App.main). */
    public DALFacade createDALFacade() {
        return new DALFacade(
                // Iteration 1
                createChapterDAO(), createComponentDAO(), createComponentContentDAO(), createGlossaryDAO(),
                // UC-05 (Moiz Tariq)
                createMultipleChoiceQuestionDAO(),
                // UC-06 (Wabil Rehman)
                createVocabularyMatchingQuestionDAO(),
                // UC-07 (Haroon Noor)
                createSentenceCompletionQuestionDAO(),
                // UC-08 (Muhammad Ahmed)
                createTranslationQuestionDAO(),
                // UC-09 (Muhammad Ahmed)
                createPersianTypingQuestionDAO(),
                // Iteration 2 common
                createExerciseConfigurationDAO(), createQuestionDAO());
    }
}
