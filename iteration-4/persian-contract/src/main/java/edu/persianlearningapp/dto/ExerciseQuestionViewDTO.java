package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Iteration 4 (WP-01, Moiz Tariq): one exercise question AS THE LEARNER SEES IT (presentation DTO).
 *
 * It carries only what the answer area needs and never a correct answer:
 *   - multiple choice      : the options (id + text, no "correct" flag);
 *   - vocabulary matching  : the left words, and the right items SORTED, so the pairing is not given away;
 *   - sentence completion  : the sentence with the blank (bodyText);
 *   - translation          : the source text (bodyText);
 *   - Persian typing       : nothing more than the prompt.
 * Model answers, alternatives and pair links stay on the server (QuestionDTO subclasses).
 */
public class ExerciseQuestionViewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final ExerciseType exerciseType;
    private final String prompt;
    private final String bodyText;
    private final List<ChoiceOptionViewDTO> options;
    private final List<String> leftItems;
    private final List<String> rightItems;

    public ExerciseQuestionViewDTO(String id, ExerciseType exerciseType, String prompt, String bodyText,
                                   List<ChoiceOptionViewDTO> options, List<String> leftItems,
                                   List<String> rightItems) {
        this.id = id;
        this.exerciseType = exerciseType;
        this.prompt = prompt;
        this.bodyText = bodyText;
        this.options = copy(options);
        this.leftItems = copy(leftItems);
        this.rightItems = copy(rightItems);
    }

    public String getId() {
        return id;
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    public String getPrompt() {
        return prompt;
    }

    /** The sentence (sentence completion) or source text (translation); null for the other types. */
    public String getBodyText() {
        return bodyText;
    }

    public List<ChoiceOptionViewDTO> getOptions() {
        return options;
    }

    public List<String> getLeftItems() {
        return leftItems;
    }

    public List<String> getRightItems() {
        return rightItems;
    }

    @Override
    public String toString() {
        return prompt;
    }

    private static <T> List<T> copy(List<T> items) {
        return Collections.unmodifiableList(items == null ? new ArrayList<T>() : new ArrayList<T>(items));
    }
}
