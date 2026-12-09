package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.FeedbackItemDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MatchingResponseDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Strategy for vocabulary matching (SRS 5.5): every configured pair the learner matched correctly
 * counts once, and score = correct pairs / configured pairs x 100 (FR-VE-04).
 *
 * A missing pair counts nothing (FR-VE-03). A DUPLICATED pair - one right item given to more than
 * one left item - counts nothing either, even if one of them would be right; otherwise giving
 * the same meaning to every word would always earn a point (FR-VE-03).
 */
public class VocabularyMatchingEvaluator implements QuestionEvaluator {

    private static final String ARROW = "  →  ";

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.VOCABULARY_MATCHING;
    }

    @Override
    public String modelAnswerOf(QuestionDTO question) {
        List<String> pairs = new ArrayList<String>();
        for (MatchingPairDTO pair : ((VocabularyMatchingQuestionDTO) question).getPairs()) {
            pairs.add(pair.getLeftItem() + ARROW + pair.getRightItem());
        }
        return String.join("؛  ", pairs);
    }

    @Override
    public QuestionResultDTO evaluate(QuestionDTO question, ResponseDTO response, int position) {
        VocabularyMatchingQuestionDTO vm = (VocabularyMatchingQuestionDTO) question;
        Map<String, String> chosen = ((MatchingResponseDTO) response).getChosenPairs();
        Map<String, Integer> timesUsed = new HashMap<String, Integer>();
        for (String right : chosen.values()) {
            Integer old = timesUsed.get(right);
            timesUsed.put(right, old == null ? 1 : old + 1);
        }

        int correctPairs = 0;
        List<FeedbackItemDTO> details = new ArrayList<FeedbackItemDTO>();
        List<String> learnerPairs = new ArrayList<String>();
        for (MatchingPairDTO pair : vm.getPairs()) {
            String learnerRight = chosen.get(pair.getLeftItem());
            boolean duplicated = learnerRight != null && timesUsed.get(learnerRight) > 1;
            boolean correct = learnerRight != null && !duplicated && learnerRight.equals(pair.getRightItem());
            if (correct) {
                correctPairs++;
            }
            String shown = learnerRight == null ? "—" : learnerRight;
            learnerPairs.add(pair.getLeftItem() + ARROW + shown);
            details.add(new FeedbackItemDTO(pair.getLeftItem() + ARROW + shown
                    + (correct ? "" : "   (درست: " + pair.getRightItem() + " — correct: " + pair.getRightItem() + ")"),
                    correct));
        }
        int total = vm.getPairs().size();
        double score = total == 0 ? 0.0 : 100.0 * correctPairs / total;                 // FR-VE-04
        ResultStatus status = correctPairs == total ? ResultStatus.CORRECT
                : correctPairs == 0 ? ResultStatus.INCORRECT : ResultStatus.PARTLY_CORRECT;
        return new QuestionResultDTO(vm.getId(), getExerciseType(), position, vm.getPrompt(),
                String.join("؛  ", learnerPairs), modelAnswerOf(vm), score, status, SimilarityType.NONE, details);
    }
}
