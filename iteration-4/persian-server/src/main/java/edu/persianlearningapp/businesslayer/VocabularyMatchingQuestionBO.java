package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Business Object for UC-06: Manage vocabulary-matching questions.
 *
 * Rules: nonblank prompt (FR-VM-01), at least two pairs (FR-VM-02), both sides of every pair
 * filled (FR-VM-03), and no duplicate or conflicting pairs that would make the matching
 * ambiguous (FR-VM-05, BR-06). The chapter glossary can be used as a source of pairs
 * (FR-VM-06) - it is only read, never changed (NFR-RL-04).
 */
public class VocabularyMatchingQuestionBO extends QuestionBO implements IVocabularyMatchingQuestionBO {

    public static final int MIN_PAIRS = 2;

    public VocabularyMatchingQuestionBO(IDALFacade dal) {
        super(dal);
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.VOCABULARY_MATCHING;
    }

    @Override
    public List<VocabularyMatchingQuestionDTO> getVocabularyMatchingQuestions(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getVocabularyMatchingQuestionsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the vocabulary-matching questions", e);
        }
    }

    @Override
    public VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(String questionId) throws BusinessException {
        requireQuestionId(questionId);
        VocabularyMatchingQuestionDTO question;
        try {
            question = dal.getVocabularyMatchingQuestionById(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the question", e);
        }
        if (question == null) {
            throw questionNotFound();
        }
        return question;
    }

    @Override
    public VocabularyMatchingQuestionDTO addVocabularyMatchingQuestion(String chapterId, String prompt, List<MatchingPairDTO> pairs)
            throws BusinessException {
        requireChapter(chapterId);
        requireExerciseTypeSelected(chapterId);
        String cleanPrompt = validatePrompt(prompt);
        List<MatchingPairDTO> cleanPairs = validatePairs(pairs);

        VocabularyMatchingQuestionDTO question = new VocabularyMatchingQuestionDTO(UUID.randomUUID().toString(),
                chapterId, nextDisplayOrder(chapterId), cleanPrompt, cleanPairs);
        try {
            dal.addVocabularyMatchingQuestion(question);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the question", e);
        }
        return question;
    }

    /** FR-EX-07, FR-VM-04: replaces the prompt and the pairs (their order is the list order). */
    @Override
    public VocabularyMatchingQuestionDTO updateVocabularyMatchingQuestion(String questionId, String prompt, List<MatchingPairDTO> pairs, int expectedVersion)
            throws BusinessException {
        String cleanPrompt = validatePrompt(prompt);
        List<MatchingPairDTO> cleanPairs = validatePairs(pairs);
        VocabularyMatchingQuestionDTO question = getVocabularyMatchingQuestion(questionId);
        OptimisticLock.checkLoadedVersion(question, expectedVersion, "question");   // Iteration 4
        question.setPrompt(cleanPrompt);
        question.setPairs(cleanPairs);
        try {
            OptimisticLock.checkSaved(dal.updateVocabularyMatchingQuestion(question), "question");   // Iteration 4: WHERE version = ?
        } catch (DALException e) {
            throw BusinessException.databaseError("updating the question", e);
        }
        return question;
    }

    /** @return true if deleted, false if the administrator cancelled (nothing changes) */
    @Override
    public boolean deleteVocabularyMatchingQuestion(String questionId, boolean confirmed) throws BusinessException {
        if (!confirmed) {
            return false;
        }
        getVocabularyMatchingQuestion(questionId);
        try {
            return dal.deleteVocabularyMatchingQuestion(questionId);
        } catch (DALException e) {
            throw BusinessException.databaseError("deleting the question", e);
        }
    }

    /**
     * FR-VM-06: the chapter's glossary words as ready-made pairs (Persian word = Urdu meaning).
     * The administrator can pick some of them; the glossary itself is not changed.
     */
    @Override
    public List<MatchingPairDTO> getGlossaryPairsForMatching(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        List<MatchingPairDTO> pairs = new ArrayList<MatchingPairDTO>();
        try {
            for (GlossaryEntryDTO entry : dal.getGlossaryEntriesByChapter(chapterId)) {
                pairs.add(new MatchingPairDTO(null, entry.getPersianWord(), entry.getUrduMeaning()));
            }
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the glossary", e);
        }
        return pairs;
    }

    /** FR-VM-02, FR-VM-03, FR-VM-05, BR-06. Returns clean copies; new pairs get an id. */
    private List<MatchingPairDTO> validatePairs(List<MatchingPairDTO> pairs) throws BusinessException {
        if (pairs == null || pairs.size() < MIN_PAIRS) {
            throw new BusinessException("pairs",
                    "کم از کم دو مکمل جوڑیاں درج کریں۔\n(Enter at least two complete pairs.)");
        }
        List<MatchingPairDTO> clean = new ArrayList<MatchingPairDTO>();
        Map<String, String> leftToRight = new HashMap<String, String>();
        Map<String, String> rightToLeft = new HashMap<String, String>();
        for (int i = 0; i < pairs.size(); i++) {
            MatchingPairDTO pair = pairs.get(i);
            if (pair == null || isBlank(pair.getLeftItem()) || isBlank(pair.getRightItem())) {
                throw new BusinessException("pairs",
                        "جوڑی نمبر " + (i + 1) + " نامکمل ہے: دونوں طرف لفظ درج کریں۔\n"
                        + "(Pair " + (i + 1) + " is incomplete: fill in both the left and the right item.)");
            }
            String left = pair.getLeftItem().trim();
            String right = pair.getRightItem().trim();
            if (left.length() > MAX_ITEM_LENGTH || right.length() > MAX_ITEM_LENGTH) {
                throw new BusinessException("pairs",
                        "جوڑی نمبر " + (i + 1) + " بہت لمبی ہے۔\n(Each item of pair " + (i + 1)
                        + " must be at most " + MAX_ITEM_LENGTH + " characters.)");
            }
            String leftKey = key(left);
            String rightKey = key(right);
            if (leftToRight.containsKey(leftKey)) {
                if (leftToRight.get(leftKey).equals(rightKey)) {
                    throw new BusinessException("pairs",
                            "جوڑی '" + left + " = " + right + "' دو بار درج ہے۔\n"
                            + "(The pair '" + left + " = " + right + "' is entered twice.)");
                }
                throw new BusinessException("pairs",
                        "'" + left + "' دو مختلف الفاظ سے جوڑا گیا ہے، اس لیے درست جوڑی واضح نہیں۔\n"
                        + "('" + left + "' is matched to two different items, so the correct match is ambiguous.)");
            }
            if (rightToLeft.containsKey(rightKey)) {
                throw new BusinessException("pairs",
                        "'" + right + "' دو مختلف الفاظ سے جوڑا گیا ہے، اس لیے درست جوڑی واضح نہیں۔\n"
                        + "('" + right + "' is matched to two different items, so the correct match is ambiguous.)");
            }
            leftToRight.put(leftKey, rightKey);
            rightToLeft.put(rightKey, leftKey);
            String id = isBlank(pair.getId()) ? UUID.randomUUID().toString() : pair.getId();
            clean.add(new MatchingPairDTO(id, left, right));
        }
        return clean;
    }

    /** FR-EX-11: moves one question a single place up or down, using the shared ordering rules of QuestionBO. */
    @Override
    public void moveVocabularyMatchingQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        moveQuestion(chapterId, questionId, up);
    }
}
