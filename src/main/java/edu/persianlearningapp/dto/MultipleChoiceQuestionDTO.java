package edu.persianlearningapp.dto;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for a multiple-choice question (UC-05): the common question data plus the
 * ordered answer options, exactly one of which is marked correct.
 */
public class MultipleChoiceQuestionDTO extends QuestionDTO {

    private List<AnswerOptionDTO> options = new ArrayList<AnswerOptionDTO>();

    public MultipleChoiceQuestionDTO() {
        setExerciseType(ExerciseType.MULTIPLE_CHOICE);
    }

    public MultipleChoiceQuestionDTO(String id, String chapterId, int displayOrder, String prompt,
                                  List<AnswerOptionDTO> options) {
        super(id, chapterId, ExerciseType.MULTIPLE_CHOICE, displayOrder, prompt);
        setOptions(options);
    }

    /** Options in their saved order. */
    public List<AnswerOptionDTO> getOptions() {
        return options;
    }

    public void setOptions(List<AnswerOptionDTO> options) {
        this.options = (options == null) ? new ArrayList<AnswerOptionDTO>() : new ArrayList<AnswerOptionDTO>(options);
    }

    /** @return the option marked correct, or null if none is marked */
    public AnswerOptionDTO getCorrectOption() {
        for (AnswerOptionDTO option : options) {
            if (option.isCorrect()) {
                return option;
            }
        }
        return null;
    }
}
