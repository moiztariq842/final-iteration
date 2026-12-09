package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MatchingResponseDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.ComponentOrientation;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vocabulary-matching answer area (FR-EA-04): every left word gets a drop-down with all the right
 * items. The right items are sorted alphabetically, not in the saved pair order, so the correct
 * match is not given away by its position.
 */
class MatchingResponseEditor implements ResponseEditor {

    static final String NOT_CHOSEN = "— منتخب کریں / choose —";

    private final String questionId;
    private final JPanel panel;
    private final Map<String, JComboBox<String>> choices = new LinkedHashMap<String, JComboBox<String>>();

    MatchingResponseEditor(VocabularyMatchingQuestionDTO question) {
        this.questionId = question.getId();
        List<String> rightItems = new ArrayList<String>();
        for (MatchingPairDTO pair : question.getPairs()) {
            rightItems.add(pair.getRightItem());
        }
        Collections.sort(rightItems);
        panel = UiStyle.clear(new GridLayout(0, 2, 16, 10));
        panel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        for (MatchingPairDTO pair : question.getPairs()) {
            JLabel left = UiStyle.label(pair.getLeftItem(), UiStyle.READING_FONT, UiStyle.TEXT);
            left.setHorizontalAlignment(JLabel.RIGHT);
            JComboBox<String> box = new JComboBox<String>();
            box.addItem(NOT_CHOSEN);
            for (String right : rightItems) {
                box.addItem(right);
            }
            box.setUI(new BasicComboBoxUI() {                                  // flat, so the theme colours apply
                @Override
                protected JButton createArrowButton() {
                    return new BasicArrowButton(BasicArrowButton.SOUTH, UiStyle.SURFACE, UiStyle.BORDER,
                            UiStyle.TEXT, UiStyle.BORDER);
                }
            });
            box.setFont(UiStyle.TEXT_FONT);
            box.setBackground(UiStyle.SURFACE);
            box.setForeground(UiStyle.TEXT);
            box.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            box.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER));
            UiStyle.setAccessibleName(box, "Meaning of " + pair.getLeftItem());
            left.setLabelFor(box);
            choices.put(pair.getLeftItem(), box);
            panel.add(left);
            panel.add(box);
        }
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public ResponseDTO getResponse() {
        Map<String, String> pairs = new LinkedHashMap<String, String>();
        for (Map.Entry<String, JComboBox<String>> entry : choices.entrySet()) {
            Object selected = entry.getValue().getSelectedItem();
            if (selected != null && !NOT_CHOSEN.equals(selected)) {
                pairs.put(entry.getKey(), (String) selected);
            }
        }
        return new MatchingResponseDTO(questionId, pairs);
    }

    @Override
    public void showResponse(ResponseDTO response) {
        Map<String, String> chosen = response instanceof MatchingResponseDTO
                ? ((MatchingResponseDTO) response).getChosenPairs() : Collections.<String, String>emptyMap();
        for (Map.Entry<String, JComboBox<String>> entry : choices.entrySet()) {
            String right = chosen.get(entry.getKey());
            entry.getValue().setSelectedItem(right == null ? NOT_CHOSEN : right);
        }
    }

    /** For tests: matches the left word with the given right item. */
    void match(String left, String right) {
        choices.get(left).setSelectedItem(right);
    }
}
