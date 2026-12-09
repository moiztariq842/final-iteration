package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-written test stub (no Mockito) for all question DAOs. One in-memory map holds every
 * question, because all exercise types share the chapter's question order. Each question
 * object holds its own options / pairs / answers, so deleting it removes them too.
 * Copies are stored and returned, so a test cannot change "saved" data by accident.
 */
public class StubQuestionDAO implements
        // UC-05 (Moiz Tariq)
        IMultipleChoiceQuestionDAO,
        // UC-06 (Wabil Rehman)
        IVocabularyMatchingQuestionDAO,
        // UC-07 (Haroon Noor)
        ISentenceCompletionQuestionDAO,
        // UC-08 (Muhammad Ahmed)
        ITranslationQuestionDAO,
        // UC-09 (Muhammad Ahmed)
        IPersianTypingQuestionDAO,
        // Iteration 2 common
        IQuestionDAO {

    public final Map<String, QuestionDTO> rows = new LinkedHashMap<String, QuestionDTO>();

    // ---------- Iteration 2 common (IQuestionDAO) ----------
    @Override
    public List<QuestionDTO> getQuestionsByChapter(String chapterId) {
        List<QuestionDTO> result = new ArrayList<QuestionDTO>();
        for (QuestionDTO q : sorted(chapterId)) {
            result.add(new QuestionDTO(q.getId(), q.getChapterId(), q.getExerciseType(), q.getDisplayOrder(),
                    q.getPrompt()));
        }
        return result;
    }

    @Override
    public void updateQuestionOrders(List<QuestionDTO> questions) {
        for (QuestionDTO q : questions) {
            QuestionDTO stored = rows.get(q.getId());
            if (stored != null) {
                stored.setDisplayOrder(q.getDisplayOrder());
            }
        }
    }

    @Override
    public void deleteQuestionsByChapter(String chapterId) {
        Iterator<QuestionDTO> it = rows.values().iterator();
        while (it.hasNext()) {
            if (it.next().getChapterId().equals(chapterId)) {
                it.remove();
            }
        }
    }

    // ---------- UC-05 Multiple choice (Moiz Tariq) ----------
    @Override
    public void addMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) {
        rows.put(question.getId(), copy(question));
    }

    @Override
    public List<MultipleChoiceQuestionDTO> getMultipleChoiceQuestionsByChapter(String chapterId) {
        return byChapter(chapterId, MultipleChoiceQuestionDTO.class);
    }

    @Override
    public MultipleChoiceQuestionDTO getMultipleChoiceQuestionById(String questionId) {
        return byId(questionId, MultipleChoiceQuestionDTO.class);
    }

    @Override
    public boolean updateMultipleChoiceQuestion(MultipleChoiceQuestionDTO question) {
        return replace(question, MultipleChoiceQuestionDTO.class);
    }

    @Override
    public boolean deleteMultipleChoiceQuestion(String questionId) {
        return remove(questionId, MultipleChoiceQuestionDTO.class);
    }

    // ---------- UC-06 Vocabulary matching (Wabil Rehman) ----------
    @Override
    public void addVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) {
        rows.put(question.getId(), copy(question));
    }

    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestionsByChapter(String chapterId) {
        return byChapter(chapterId, VocabularyMatchingQuestionDTO.class);
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestionById(String questionId) {
        return byId(questionId, VocabularyMatchingQuestionDTO.class);
    }

    @Override
    public boolean updateVocabularyMatchingQuestion(VocabularyMatchingQuestionDTO question) {
        return replace(question, VocabularyMatchingQuestionDTO.class);
    }

    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId) {
        return remove(questionId, VocabularyMatchingQuestionDTO.class);
    }

    // ---------- UC-07 Sentence completion (Haroon Noor) ----------
    @Override
    public void addSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) {
        rows.put(question.getId(), copy(question));
    }

    @Override
    public List<SentenceCompletionQuestionDTO> getSentenceCompletionQuestionsByChapter(String chapterId) {
        return byChapter(chapterId, SentenceCompletionQuestionDTO.class);
    }

    @Override
    public SentenceCompletionQuestionDTO getSentenceCompletionQuestionById(String questionId) {
        return byId(questionId, SentenceCompletionQuestionDTO.class);
    }

    @Override
    public boolean updateSentenceCompletionQuestion(SentenceCompletionQuestionDTO question) {
        return replace(question, SentenceCompletionQuestionDTO.class);
    }

    @Override
    public boolean deleteSentenceCompletionQuestion(String questionId) {
        return remove(questionId, SentenceCompletionQuestionDTO.class);
    }

    // ---------- UC-08 Translation (Muhammad Ahmed) ----------
    @Override
    public void addTranslationQuestion(TranslationQuestionDTO question) {
        rows.put(question.getId(), copy(question));
    }

    @Override
    public List<TranslationQuestionDTO> getTranslationQuestionsByChapter(String chapterId) {
        return byChapter(chapterId, TranslationQuestionDTO.class);
    }

    @Override
    public TranslationQuestionDTO getTranslationQuestionById(String questionId) {
        return byId(questionId, TranslationQuestionDTO.class);
    }

    @Override
    public boolean updateTranslationQuestion(TranslationQuestionDTO question) {
        return replace(question, TranslationQuestionDTO.class);
    }

    @Override
    public boolean deleteTranslationQuestion(String questionId) {
        return remove(questionId, TranslationQuestionDTO.class);
    }

    // ---------- UC-09 Persian typing (Muhammad Ahmed) ----------
    @Override
    public void addPersianTypingQuestion(PersianTypingQuestionDTO question) {
        rows.put(question.getId(), copy(question));
    }

    @Override
    public List<PersianTypingQuestionDTO> getPersianTypingQuestionsByChapter(String chapterId) {
        return byChapter(chapterId, PersianTypingQuestionDTO.class);
    }

    @Override
    public PersianTypingQuestionDTO getPersianTypingQuestionById(String questionId) {
        return byId(questionId, PersianTypingQuestionDTO.class);
    }

    @Override
    public boolean updatePersianTypingQuestion(PersianTypingQuestionDTO question) {
        return replace(question, PersianTypingQuestionDTO.class);
    }

    @Override
    public boolean deletePersianTypingQuestion(String questionId) {
        return remove(questionId, PersianTypingQuestionDTO.class);
    }

    // ---------- helpers shared by all question types ----------
    List<QuestionDTO> sorted(String chapterId) {
        List<QuestionDTO> result = new ArrayList<QuestionDTO>();
        for (QuestionDTO q : rows.values()) {
            if (q.getChapterId().equals(chapterId)) {
                result.add(q);
            }
        }
        Collections.sort(result, new Comparator<QuestionDTO>() {
            @Override
            public int compare(QuestionDTO a, QuestionDTO b) {
                return Integer.compare(a.getDisplayOrder(), b.getDisplayOrder());
            }
        });
        return result;
    }

    <T extends QuestionDTO> List<T> byChapter(String chapterId, Class<T> type) {
        List<T> result = new ArrayList<T>();
        for (QuestionDTO q : sorted(chapterId)) {
            if (type.isInstance(q)) {
                result.add(type.cast(copy(q)));
            }
        }
        return result;
    }

    <T extends QuestionDTO> T byId(String questionId, Class<T> type) {
        QuestionDTO q = rows.get(questionId);
        return type.isInstance(q) ? type.cast(copy(q)) : null;
    }

    <T extends QuestionDTO> boolean replace(T question, Class<T> type) {
        if (!type.isInstance(rows.get(question.getId()))) {
            return false;
        }
        rows.put(question.getId(), copy(question));
        return true;
    }

    boolean remove(String questionId, Class<? extends QuestionDTO> type) {
        if (!type.isInstance(rows.get(questionId))) {
            return false;
        }
        rows.remove(questionId);
        return true;
    }

    /** A deep copy, so the test and the "database" never share an object. */
    static QuestionDTO copy(QuestionDTO q) {
        // UC-05 (Moiz Tariq)
        if (q instanceof MultipleChoiceQuestionDTO) {
            List<AnswerOptionDTO> options = new ArrayList<AnswerOptionDTO>();
            for (AnswerOptionDTO o : ((MultipleChoiceQuestionDTO) q).getOptions()) {
                options.add(new AnswerOptionDTO(o.getId(), o.getText(), o.isCorrect()));
            }
            return new MultipleChoiceQuestionDTO(q.getId(), q.getChapterId(), q.getDisplayOrder(), q.getPrompt(), options);
        }
        // UC-06 (Wabil Rehman)
        if (q instanceof VocabularyMatchingQuestionDTO) {
            List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();
            for (MatchingPairDTO p : ((VocabularyMatchingQuestionDTO) q).getPairs()) {
                pairs.add(new MatchingPairDTO(p.getId(), p.getLeftItem(), p.getRightItem()));
            }
            return new VocabularyMatchingQuestionDTO(q.getId(), q.getChapterId(), q.getDisplayOrder(), q.getPrompt(),
                    pairs);
        }
        // UC-07 (Haroon Noor)
        if (q instanceof SentenceCompletionQuestionDTO) {
            SentenceCompletionQuestionDTO s = (SentenceCompletionQuestionDTO) q;
            return new SentenceCompletionQuestionDTO(s.getId(), s.getChapterId(), s.getDisplayOrder(), s.getPrompt(),
                    s.getSentence(), s.getModelCompletion(), s.getAlternativeCompletions());
        }
        // UC-08 (Muhammad Ahmed)
        if (q instanceof TranslationQuestionDTO) {
            TranslationQuestionDTO t = (TranslationQuestionDTO) q;
            return new TranslationQuestionDTO(t.getId(), t.getChapterId(), t.getDisplayOrder(), t.getPrompt(),
                    t.getSourceText(), t.getModelTranslation(), t.getAlternativeTranslations());
        }
        // UC-09 (Muhammad Ahmed)
        if (q instanceof PersianTypingQuestionDTO) {
            PersianTypingQuestionDTO p = (PersianTypingQuestionDTO) q;
            return new PersianTypingQuestionDTO(p.getId(), p.getChapterId(), p.getDisplayOrder(), p.getPrompt(),
                    p.getModelAnswer(), p.getAlternativeAnswers());
        }
        // Iteration 2 common: a question with only the common data
        return new QuestionDTO(q.getId(), q.getChapterId(), q.getExerciseType(), q.getDisplayOrder(), q.getPrompt());
    }
}
