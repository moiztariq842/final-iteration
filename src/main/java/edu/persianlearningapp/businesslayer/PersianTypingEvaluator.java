package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;
import edu.persianlearningapp.dto.TextResponseDTO;

/**
 * Strategy for Persian typing (SRS 5.8): normalized Levenshtein similarity of the learner's text
 * against EACH accepted answer (FR-PE-01 to FR-PE-03); the best one, times 100, is the score
 * (FR-PE-04, BR-11). An exact normalized match therefore scores 100 (FR-PE-05). The result is
 * labelled a character-similarity score (FR-PE-07, BR-13).
 */
public class PersianTypingEvaluator implements QuestionEvaluator {

    private final ITextNormalizer normalizer;
    private final LevenshteinSimilarity levenshtein;

    public PersianTypingEvaluator(ITextNormalizer normalizer, LevenshteinSimilarity levenshtein) {
        this.normalizer = normalizer;
        this.levenshtein = levenshtein;
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.PERSIAN_TYPING;
    }

    @Override
    public String modelAnswerOf(QuestionDTO question) {
        return ((PersianTypingQuestionDTO) question).getModelAnswer();
    }

    @Override
    public QuestionResultDTO evaluate(QuestionDTO question, ResponseDTO response, int position) {
        PersianTypingQuestionDTO pt = (PersianTypingQuestionDTO) question;
        String answer = ((TextResponseDTO) response).getText();
        String normalizedAnswer = normalizer.normalize(answer);
        double best = 0.0;
        if (!normalizedAnswer.isEmpty()) {
            for (String accepted : pt.getAcceptedAnswers()) {
                best = Math.max(best, levenshtein.similarity(normalizedAnswer, normalizer.normalize(accepted)));
            }
        }
        return new QuestionResultDTO(pt.getId(), getExerciseType(), position, pt.getPrompt(), answer.trim(),
                pt.getModelAnswer(), best * 100.0, ResultStatus.SIMILARITY, SimilarityType.LEVENSHTEIN, null);
    }
}
