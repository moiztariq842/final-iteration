package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.TextResponseDTO;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.ComponentOrientation;

/**
 * Typed answer area (FR-EA-05) for sentence completion, translation and Persian typing.
 * It can show a piece of text above the box - the sentence with its blank, or the text to
 * translate - and gives a right-to-left text box for Persian or Urdu (NFR-US-02).
 */
class TextResponseEditor implements ResponseEditor {

    private final String questionId;
    private final JPanel panel = UiStyle.clear(new BorderLayout(0, 10));
    private final JTextArea answer;

    /**
     * @param context     the sentence or source text to show above the box, or null
     * @param answerLabel what to type, e.g. "Your translation"
     * @param rows        1 for a short answer, more for a translation
     */
    TextResponseEditor(String questionId, String context, String answerLabel, int rows) {
        this.questionId = questionId;
        if (context != null) {
            JTextArea shown = UiStyle.readingText(context, UiStyle.READING_FONT.deriveFont(java.awt.Font.BOLD));
            JPanel box = new JPanel(new BorderLayout());
            box.setBackground(UiStyle.PRIMARY_LIGHT);
            box.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            box.add(shown, BorderLayout.CENTER);
            panel.add(box, BorderLayout.NORTH);
        }
        answer = new JTextArea(rows, 30);
        answer.setFont(UiStyle.READING_FONT);
        answer.setLineWrap(true);
        answer.setWrapStyleWord(true);
        answer.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        UiStyle.setAccessibleName(answer, answerLabel);
        JLabel label = UiStyle.label(answerLabel, UiStyle.SMALL_FONT.deriveFont(java.awt.Font.BOLD), UiStyle.MUTED_TEXT);
        label.setHorizontalAlignment(JLabel.RIGHT);
        label.setLabelFor(answer);
        JPanel answerBox = UiStyle.clear(new BorderLayout(0, 4));
        answerBox.add(label, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(answer);
        scroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER));
        answerBox.add(scroll, BorderLayout.CENTER);
        panel.add(answerBox, BorderLayout.CENTER);
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public ResponseDTO getResponse() {
        return new TextResponseDTO(questionId, answer.getText());
    }

    @Override
    public void showResponse(ResponseDTO response) {
        answer.setText(response instanceof TextResponseDTO && ((TextResponseDTO) response).getText() != null
                ? ((TextResponseDTO) response).getText() : "");
    }

    /** For tests: types an answer. */
    void type(String text) {
        answer.setText(text);
    }
}
