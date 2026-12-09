package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.FeedbackItemDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.SimilarityType;
import edu.persianlearningapp.dto.TextResponseDTO;

import java.util.Collections;
import java.util.regex.Matcher;

/**
 * Strategy for sentence completion (SRS 5.6): the learner's text and every accepted completion
 * are normalized (FR-CE-01); a match with any of them scores 100 (FR-CE-02), anything else 0
 * (FR-CE-03). The feedback also shows the sentence completed with the model answer.
 */
public class SentenceCompletionEvaluator implements QuestionEvaluator {

    private final ITextNormalizer normalizer;

    public SentenceCompletionEvaluator(ITextNormalizer normalizer) {
        this.normalizer = normalizer;
    }

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.SENTENCE_COMPLETION;
    }

    @Override
    public String modelAnswerOf(QuestionDTO question) {
        return ((SentenceCompletionQuestionDTO) question).getModelCompletion();
    }

    @Override
    public QuestionResultDTO evaluate(QuestionDTO question, ResponseDTO response, int position) {
        SentenceCompletionQuestionDTO sc = (SentenceCompletionQuestionDTO) question;
        String answer = ((TextResponseDTO) response).getText();
        String normalizedAnswer = normalizer.normalize(answer);
        boolean correct = false;
        for (String accepted : sc.getAcceptedAnswers()) {
            if (!normalizedAnswer.isEmpty() && normalizedAnswer.equals(normalizer.normalize(accepted))) {
                correct = true;                                                         // FR-CE-02
                break;
            }
        }
        String completed = sc.getSentence() == null ? sc.getModelCompletion()
                : sc.getSentence().replaceFirst("_{3,}", Matcher.quoteReplacement(sc.getModelCompletion()));
        return new QuestionResultDTO(sc.getId(), getExerciseType(), position, sc.getPrompt(),
                answer.trim(), sc.getModelCompletion(), correct ? 100.0 : 0.0,
                correct ? ResultStatus.CORRECT : ResultStatus.INCORRECT, SimilarityType.NONE,
                Collections.singletonList(new FeedbackItemDTO(completed, true)));
    }
}
