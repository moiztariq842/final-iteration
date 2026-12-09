package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ChoiceOptionViewDTO;
import edu.persianlearningapp.dto.ChoiceResponseDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Multiple-choice answer area (FR-EA-03): one large option button per answer option, in the
 * administrator's order; only one can be chosen. Keyboard: Tab to an option, Space to choose it.
 */
class ChoiceResponseEditor implements ResponseEditor {

    private final String questionId;
    private final JPanel panel = UiStyle.clear(null);
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, JRadioButton> buttons = new LinkedHashMap<String, JRadioButton>();

    ChoiceResponseEditor(ExerciseQuestionViewDTO question) {
        this.questionId = question.getId();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        for (ChoiceOptionViewDTO option : question.getOptions()) {   // Iteration 4: no "correct" flag
            JRadioButton button = new JRadioButton(option.getText());
            button.setFont(UiStyle.READING_FONT);
            button.setForeground(UiStyle.TEXT);
            button.setOpaque(false);
            button.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            button.setAlignmentX(Component.RIGHT_ALIGNMENT);
            button.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
            group.add(button);
            buttons.put(option.getId(), button);
            panel.add(button);
        }
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public ResponseDTO getResponse() {
        for (Map.Entry<String, JRadioButton> entry : buttons.entrySet()) {
            if (entry.getValue().isSelected()) {
                return new ChoiceResponseDTO(questionId, entry.getKey());
            }
        }
        return new ChoiceResponseDTO(questionId, null);
    }

    @Override
    public void showResponse(ResponseDTO response) {
        group.clearSelection();
        if (response instanceof ChoiceResponseDTO) {
            JRadioButton button = buttons.get(((ChoiceResponseDTO) response).getSelectedOptionId());
            if (button != null) {
                button.setSelected(true);
            }
        }
    }

    /** For tests: chooses the option with the given text. */
    void choose(String optionText) {
        for (JRadioButton button : buttons.values()) {
            if (button.getText().equals(optionText)) {
                button.setSelected(true);
            }
        }
    }
}
