package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseConfigurationBO;
import edu.persianlearningapp.businesslayer.IVocabularyMatchingQuestionBO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for UC-06: Manage vocabulary-matching questions.
 * The editor has a prompt and a table of pairs. "Add from glossary" copies words from the
 * chapter's glossary into the table (FR-VM-06); the glossary itself is not changed.
 */
public class VocabularyMatchingUI extends QuestionListUI<VocabularyMatchingQuestionDTO> {

    private static final long serialVersionUID = 1L;

    private final IVocabularyMatchingQuestionBO questions;

    /** Interface Segregation: this screen needs only the vocabulary-matching operations, not the whole facade. */
    public VocabularyMatchingUI(IVocabularyMatchingQuestionBO questions, IExerciseConfigurationBO exerciseTypes) {
        super("UC-06", ExerciseType.VOCABULARY_MATCHING, exerciseTypes);
        this.questions = questions;
    }

    @Override
    protected List<VocabularyMatchingQuestionDTO> loadQuestions(String chapterId) throws BusinessException {
        return questions.getVocabularyMatchingQuestions(chapterId);
    }

    @Override
    protected String describe(VocabularyMatchingQuestionDTO question) {
        return question.getPrompt() + "    [" + question.getPairs().size() + " جوڑیاں / pairs]";
    }

    @Override
    protected String dependentData(VocabularyMatchingQuestionDTO question) {
        List<String> texts = new ArrayList<String>();
        for (MatchingPairDTO pair : question.getPairs()) {
            texts.add(pair.toString());
        }
        return question.getPairs().size() + " جوڑیاں — pairs: " + String.join("، ", texts);
    }

    @Override
    protected boolean deleteQuestion(String questionId, boolean confirmed) throws BusinessException {
        return questions.deleteVocabularyMatchingQuestion(questionId, confirmed);
    }

    @Override
    protected void moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        questions.moveVocabularyMatchingQuestion(chapterId, questionId, up);
    }

    @Override
    protected boolean showEditor(final VocabularyMatchingQuestionDTO existing) {
        final JTextArea prompt = rtlArea(existing == null ? "" : textOf(existing.getPrompt()), 2);
        final RowTableEditor pairs = new RowTableEditor(
                new String[] {"بایاں (فارسی) — Left (Persian)", "دایاں (اردو) — Right (Urdu)"},
                new Class<?>[] {String.class, String.class},
                "جوڑی (pair)");
        if (existing == null) {
            pairs.addRow("", "");
            pairs.addRow("", "");
        } else {
            for (MatchingPairDTO pair : existing.getPairs()) {
                pairs.addRowWithId(pair.getId(), pair.getLeftItem(), pair.getRightItem());
            }
        }
        JButton fromGlossary = new JButton("لغت سے شامل کریں — Add from glossary");
        fromGlossary.setFont(UiStyle.SMALL_FONT);
        fromGlossary.addActionListener(e -> addFromGlossary((Component) e.getSource(), pairs));
        pairs.addButton(fromGlossary);

        JPanel panel = form(
                "سوال کی ہدایت — Prompt:", prompt,
                "درست جوڑیاں (کم از کم دو) — Correct pairs (at least two):", pairs);

        return runEditor(existing == null, panel, () -> {
            List<MatchingPairDTO> list = new ArrayList<MatchingPairDTO>();
            for (Object[] row : pairs.getRows()) {
                list.add(new MatchingPairDTO((String) row[2], (String) row[0], (String) row[1]));
            }
            if (existing == null) {
                questions.addVocabularyMatchingQuestion(chapterId, prompt.getText(), list);
            } else {
                questions.updateVocabularyMatchingQuestion(existing.getId(), prompt.getText(), list,
                        existing.getVersion());   // Iteration 4: optimistic locking
            }
        });
    }

    /** FR-VM-06: lets the administrator pick words from the chapter glossary. */
    private void addFromGlossary(Component parent, RowTableEditor pairs) {
        try {
            List<MatchingPairDTO> glossaryPairs = questions.getGlossaryPairsForMatching(chapterId);
            if (glossaryPairs.isEmpty()) {
                JOptionPane.showMessageDialog(parent,
                        "اس باب کی لغت خالی ہے۔ (This chapter's glossary has no words yet.)",
                        "لغت — Glossary", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            JList<MatchingPairDTO> list = new JList<MatchingPairDTO>(glossaryPairs.toArray(new MatchingPairDTO[0]));
            list.setFont(UiStyle.TEXT_FONT);
            list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            list.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            list.setVisibleRowCount(10);
            int answer = JOptionPane.showConfirmDialog(parent, new JScrollPane(list),
                    "لغت سے الفاظ منتخب کریں — Choose glossary words (Ctrl+click for several)",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer == JOptionPane.OK_OPTION) {
                for (MatchingPairDTO pair : list.getSelectedValuesList()) {
                    pairs.addRow(pair.getLeftItem(), pair.getRightItem());
                }
            }
        } catch (BusinessException ex) {
            showError(ex.getMessage());
        }
    }
}
