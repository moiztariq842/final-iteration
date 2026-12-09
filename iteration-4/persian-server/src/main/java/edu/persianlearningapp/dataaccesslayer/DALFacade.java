package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import java.util.List;

/**
 * FACADE PATTERN (data side) - implementation of IDALFacade.
 *
 * It receives every DAO through its constructor (dependency injection) and simply
 * delegates every call to the right DAO. It does not know which kind of DAO it was
 * given (MySQL in the app, stubs in the tests) and contains no business rules.
 */
public class DALFacade implements IDALFacade {

    // ---------- Iteration 1 ----------
    private final IChapterDAO chapterDAO;
    private final IComponentDAO componentDAO;
    private final IComponentContentDAO componentContentDAO;
    private final IGlossaryDAO glossaryDAO;
    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
    private final IMultipleChoiceQuestionDAO multipleChoiceQuestionDAO;
    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
    private final IVocabularyMatchingQuestionDAO vocabularyMatchingQuestionDAO;
    // ---------- UC-07 Sentence completion (Haroon Noor) ----------
    private final ISentenceCompletionQuestionDAO sentenceCompletionQuestionDAO;
    // ---------- UC-08 Translation (Muhammad Ahmed) ----------
    private final ITranslationQuestionDAO translationQuestionDAO;
    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    private final IPersianTypingQuestionDAO persianTypingQuestionDAO;
    // ---------- Iteration 2 common ----------
    private final IExerciseConfigurationDAO exerciseConfigurationDAO;
    private final IQuestionDAO questionDAO;

    /** Every DAO is passed in from outside (App.main / the tests); none may be null. */
    public DALFacade(IChapterDAO chapterDAO, IComponentDAO componentDAO,
                     IComponentContentDAO componentContentDAO, IGlossaryDAO glossaryDAO,
                     // UC-05 (Moiz Tariq)
                     IMultipleChoiceQuestionDAO multipleChoiceQuestionDAO,
                     // UC-06 (Wabil Rehman)
                     IVocabularyMatchingQuestionDAO vocabularyMatchingQuestionDAO,
                     // UC-07 (Haroon Noor)
                     ISentenceCompletionQuestionDAO sentenceCompletionQuestionDAO,
                     // UC-08 (Muhammad Ahmed)
                     ITranslationQuestionDAO translationQuestionDAO,
                     // UC-09 (Muhammad Ahmed)
                     IPersianTypingQuestionDAO persianTypingQuestionDAO,
                     // Iteration 2 common
                     IExerciseConfigurationDAO exerciseConfigurationDAO, IQuestionDAO questionDAO) {
        this.chapterDAO = require(chapterDAO);
        this.componentDAO = require(componentDAO);
        this.componentContentDAO = require(componentContentDAO);
        this.glossaryDAO = require(glossaryDAO);
        // UC-05 (Moiz Tariq)
        this.multipleChoiceQuestionDAO = require(multipleChoiceQuestionDAO);
        // UC-06 (Wabil Rehman)
        this.vocabularyMatchingQuestionDAO = require(vocabularyMatchingQuestionDAO);
        // UC-07 (Haroon Noor)
        this.sentenceCompletionQuestionDAO = require(sentenceCompletionQuestionDAO);
        // UC-08 (Muhammad Ahmed)
        this.translationQuestionDAO = require(translationQuestionDAO);
        // UC-09 (Muhammad Ahmed)
        this.persianTypingQuestionDAO = require(persianTypingQuestionDAO);
        // Iteration 2 common
        this.exerciseConfigurationDAO = require(exerciseConfigurationDAO);
        this.questionDAO = require(questionDAO);
    }

    private static <T> T require(T dao) {
        if (dao == null) {
            throw new IllegalArgumentException("All DAOs are required.");
        }
        return dao;
    }

    // ---------- Chapters (UC-01) -> chapterDAO ----------
    @Override
    public void addChapter(ChapterDTO chapter) throws DALException {
        chapterDAO.addChapter(chapter);
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws DALException {
        return chapterDAO.getAllChapters();
    }

    @Override
    public ChapterDTO getChapterById(String chapterId) throws DALException {
        return chapterDAO.getChapterById(chapterId);
    }

    @Override
    public boolean updateChapter(ChapterDTO chapter) throws DALException {
        return chapterDAO.updateChapter(chapter);
    }

    @Override
    public boolean deleteChapter(String chapterId) throws DALException {
        return chapterDAO.deleteChapter(chapterId);
    }

    // ---------- Chapter structure (UC-02) -> componentDAO ----------
    @Override
    public List<ChapterComponentDTO> getComponentsByChapter(String chapterId) throws DALException {
        return componentDAO.getComponentsByChapter(chapterId);
    }

    @Override
    public ChapterComponentDTO getComponentById(String componentId) throws DALException {
        return componentDAO.getComponentById(componentId);
    }

    @Override
    public void saveStructure(String chapterId, List<ChapterComponentDTO> components) throws DALException {
        componentDAO.saveStructure(chapterId, components);
    }

    @Override
    public void deleteComponentsByChapter(String chapterId) throws DALException {
        componentDAO.deleteComponentsByChapter(chapterId);
    }

    // ---------- Component content (UC-03) -> componentContentDAO ----------
    @Override
    public ComponentContentDTO getContent(String componentId) throws DALException {
        return componentContentDAO.getContent(componentId);
    }

    @Override
    public void saveContent(ComponentContentDTO content) throws DALException {
        componentContentDAO.saveContent(content);
    }

    @Override
    public void deleteContent(String componentId) throws DALException {
        componentContentDAO.deleteContent(componentId);
    }

    // ---------- Glossary (UC-04) -> glossaryDAO ----------
    @Override
    public void addGlossaryEntry(GlossaryEntryDTO entry) throws DALException {
        glossaryDAO.addGlossaryEntry(entry);
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntriesByChapter(String chapterId) throws DALException {
        return glossaryDAO.getGlossaryEntriesByChapter(chapterId);
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntryById(String entryId) throws DALException {
        return glossaryDAO.getGlossaryEntryById(entryId);
    }

    @Override
    public boolean updateGlossaryEntry(GlossaryEntryDTO entry) throws DALException {
        return glossaryDAO.updateGlossaryEntry(entry);
    }

    @Override
    public boolean deleteGlossaryEntry(String entryId) throws DALException {
        return glossaryDAO.deleteGlossaryEntry(entryId);
    }

    @Override
    public void deleteGlossaryEntriesByChapter(String chapterId) throws DALException {
        glossaryDAO.deleteGlossaryEntriesByChapter(chapterId);
    }

    // ---------- Iteration 2 common: exercise configuration -> exerciseConfigurationDAO ----------
    @Override
    public List<ExerciseType> getExerciseTypesByChapter(String chapterId) throws DALException {
        return exerciseConfigurationDAO.getExerciseTypesByChapter(chapterId);
    }

    @Override
    public void saveExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes) throws DALException {
        exerciseConfigurationDAO.saveExerciseTypes(chapterId, exerciseTypes);
    }

    @Override
    public void deleteExerciseTypesByChapter(String chapterId) throws DALException {
        exerciseConfigurationDAO.deleteExerciseTypesByChapter(chapterId);
    }

    // ---------- Iteration 2 common: question order -> questionDAO ----------
    @Override
    public List<QuestionDTO> getQuestionsByChapter(String chapterId) throws DALException {
        return questionDAO.getQuestionsByChapter(chapterId);
    }

    @Override
    public void updateQuestionOrders(List<QuestionDTO> questions) throws DALException {
        questionDAO.updateQuestionOrders(questions);
    }

    @Override
    public void deleteQuestionsByChapter(String chapterId) throws DALException {
        questionDAO.deleteQuestionsByChapter(chapterId);
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) -> multipleChoiceQuestionDAO ----------
    @Override
    public void addMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) throws DALException {
        multipleChoiceQuestionDAO.addMultipleChoiceQuestion(question);
    }

    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestionsByChapter(String chapterId) throws DALException {
        return multipleChoiceQuestionDAO.getMultipleChoiceQuestionsByChapter(chapterId);
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestionById(String questionId) throws DALException {
        return multipleChoiceQuestionDAO.getMultipleChoiceQuestionById(questionId);
    }

    @Override
    public boolean updateMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) throws DALException {
        return multipleChoiceQuestionDAO.updateMultipleChoiceQuestion(question);
    }

    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId) throws DALException {
        return multipleChoiceQuestionDAO.deleteMultipleChoiceQuestion(questionId);
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) -> vocabularyMatchingQuestionDAO ----------
    @Override
    public void addVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) throws DALException {
        vocabularyMatchingQuestionDAO.addVocabularyMatchingQuestion(question);
    }

    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestionsByChapter(String chapterId)
            throws DALException {
        return vocabularyMatchingQuestionDAO.getVocabularyMatchingQuestionsByChapter(chapterId);
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestionById(String questionId) throws DALException {
        return vocabularyMatchingQuestionDAO.getVocabularyMatchingQuestionById(questionId);
    }

    @Override
    public boolean updateVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) throws DALException {
        return vocabularyMatchingQuestionDAO.updateVocabularyMatchingQuestion(question);
    }

    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId) throws DALException {
        return vocabularyMatchingQuestionDAO.deleteVocabularyMatchingQuestion(questionId);
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) -> sentenceCompletionQuestionDAO ----------
    @Override
    public void addSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) throws DALException {
        sentenceCompletionQuestionDAO.addSentenceCompletionQuestion(question);
    }

    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestionsByChapter(String chapterId)
            throws DALException {
        return sentenceCompletionQuestionDAO.getSentenceCompletionQuestionsByChapter(chapterId);
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestionById(String questionId) throws DALException {
        return sentenceCompletionQuestionDAO.getSentenceCompletionQuestionById(questionId);
    }

    @Override
    public boolean updateSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) throws DALException {
        return sentenceCompletionQuestionDAO.updateSentenceCompletionQuestion(question);
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId) throws DALException {
        return sentenceCompletionQuestionDAO.deleteSentenceCompletionQuestion(questionId);
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) -> translationQuestionDAO ----------
    @Override
    public void addTranslationQuestion(TranslationQuestionDTO question) throws DALException {
        translationQuestionDAO.addTranslationQuestion(question);
    }

    @Override
    public List<TranslationQuestionDTO> getTranslationQuestionsByChapter(String chapterId) throws DALException {
        return translationQuestionDAO.getTranslationQuestionsByChapter(chapterId);
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestionById(String questionId) throws DALException {
        return translationQuestionDAO.getTranslationQuestionById(questionId);
    }

    @Override
    public boolean updateTranslationQuestion(TranslationQuestionDTO question) throws DALException {
        return translationQuestionDAO.updateTranslationQuestion(question);
    }

    @Override
    public boolean deleteTranslationQuestion(String questionId) throws DALException {
        return translationQuestionDAO.deleteTranslationQuestion(questionId);
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) -> persianTypingQuestionDAO ----------
    @Override
    public void addPersianTypingQuestion(PersianTypingQuestionDTO question) throws DALException {
        persianTypingQuestionDAO.addPersianTypingQuestion(question);
    }

    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestionsByChapter(String chapterId) throws DALException {
        return persianTypingQuestionDAO.getPersianTypingQuestionsByChapter(chapterId);
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestionById(String questionId) throws DALException {
        return persianTypingQuestionDAO.getPersianTypingQuestionById(questionId);
    }

    @Override
    public boolean updatePersianTypingQuestion(PersianTypingQuestionDTO question) throws DALException {
        return persianTypingQuestionDAO.updatePersianTypingQuestion(question);
    }

    @Override
    public boolean deletePersianTypingQuestion(String questionId) throws DALException {
        return persianTypingQuestionDAO.deletePersianTypingQuestion(questionId);
    }
}
