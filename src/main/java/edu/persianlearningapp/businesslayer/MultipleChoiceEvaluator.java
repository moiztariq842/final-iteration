package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChoiceResponseDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ResultStatus;
import edu.persianlearningapp.dto.SimilarityType;

/**
 * Strategy for multiple choice (SRS 5.4): the selected option is compared with the option the
 * administrator marked correct; correct = 100 (FR-ME-02), anything else = 0 (FR-ME-03).
 * Options are compared by id, so two options with similar text can never be confused.
 */
public class MultipleChoiceEvaluator implements QuestionEvaluator {

    @Override
    public ExerciseType getExerciseType() {
        return ExerciseType.MULTIPLE_CHOICE;
    }

    @Override
    public String modelAnswerOf(QuestionDTO question) {
        AnswerOptionDTO correct = ((MultipleChoiceQuestionDTO) question).getCorrectOption();
        return correct == null ? "" : correct.getText();
    }

    @Override
    public QuestionResultDTO evaluate(QuestionDTO question, ResponseDTO response, int position) {
        MultipleChoiceQuestionDTO mc = (MultipleChoiceQuestionDTO) question;
        String selectedId = ((ChoiceResponseDTO) response).getSelectedOptionId();
        AnswerOptionDTO correct = mc.getCorrectOption();
        boolean isCorrect = correct != null && correct.getId().equals(selectedId);   // FR-ME-01
        return new QuestionResultDTO(mc.getId(), getExerciseType(), position, mc.getPrompt(),
                textOf(mc, selectedId), modelAnswerOf(mc), isCorrect ? 100.0 : 0.0,
                isCorrect ? ResultStatus.CORRECT : ResultStatus.INCORRECT, SimilarityType.NONE, null);
    }

    private static String textOf(MultipleChoiceQuestionDTO question, String optionId) {
        for (AnswerOptionDTO option : question.getOptions()) {
            if (option.getId().equals(optionId)) {
                return option.getText();
            }
        }
        throw new IllegalArgumentException("The selected option does not belong to question " + question.getId());
    }
}
