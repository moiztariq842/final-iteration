package edu.persianlearningapp.dto;

/**
 * The learner's typed response to a sentence-completion, translation or Persian-typing
 * question (FR-EA-05). The text is kept exactly as typed; normalization happens only
 * when it is evaluated.
 */
public class TextResponseDTO extends ResponseDTO {

    private final String text;

    public TextResponseDTO(String questionId, String text) {
        super(questionId);
        this.text = text;
    }

    public String getText() {
        return text;
    }

    @Override
    public boolean isAnswered() {
        return text != null && !text.trim().isEmpty();
    }
}
