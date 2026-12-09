package edu.persianlearningapp.dto;

/**
 * The learner's response to a multiple-choice question: the id of the selected option
 * (FR-EA-03), or null when nothing is selected.
 */
public class ChoiceResponseDTO extends ResponseDTO {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String selectedOptionId;

    public ChoiceResponseDTO(String questionId, String selectedOptionId) {
        super(questionId);
        this.selectedOptionId = selectedOptionId;
    }

    public String getSelectedOptionId() {
        return selectedOptionId;
    }

    @Override
    public boolean isAnswered() {
        return selectedOptionId != null && !selectedOptionId.trim().isEmpty();
    }
}
