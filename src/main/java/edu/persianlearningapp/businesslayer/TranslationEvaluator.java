package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;
import edu.persianlearningapp.dto.TextResponseDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;

import java.util.List;

/**
 * Strategy for translation (SRS 5.7): smoothed sentence-level BLEU of the learner's normalized
 * words against EACH accepted translation separately (FR-TE-02); the best one, times 100, is the
 * score (FR-TE-07, BR-11). The result is labelled a textual-similarity score (FR-TE-09, BR-13).
 */
public class TranslationEvaluator implements QuestionEvaluator {

    private final ITextNormalizer normalizer;
    private final BleuScorer bleu;

    public TranslationEvaluator(ITextNormalizer normalizer, BleuScorer bleu) {
        this.normalizer = normalizer;
        this.bleu = bleu;
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.TRANSLATION;
    }

    @Override
    public String modelAnswerOf(QuestionDTO question) {
        return ((TranslationQuestionDTO) question).getModelTranslation();
    }

    @Override
    public QuestionResultDTO evaluate(QuestionDTO question, ResponseDTO response, int position) {
        TranslationQuestionDTO tr = (TranslationQuestionDTO) question;
        String answer = ((TextResponseDTO) response).getText();
        List<String> candidate = normalizer.tokenize(answer);
        double best = 0.0;
        for (String accepted : tr.getAcceptedAnswers()) {
            best = Math.max(best, bleu.score(candidate, normalizer.tokenize(accepted)));
        }
        return new QuestionResultDTO(tr.getId(), getExerciseType(), position, tr.getPrompt(), answer.trim(),
                tr.getModelTranslation(), best * 100.0, ResultStatus.SIMILARITY, SimilarityType.BLEU, null);
    }
}
