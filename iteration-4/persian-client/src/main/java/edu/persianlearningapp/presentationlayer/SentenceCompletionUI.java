package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseConfigurationBO;
import edu.persianlearningapp.businesslayer.ISentenceCompletionQuestionBO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.List;

/**
 * Screen for UC-07: Manage sentence-completion questions.
 * The editor has a prompt, the incomplete sentence (the missing text is marked with ___,
 * a button inserts it), the model completion and a table of alternative completions.
 */
public class SentenceCompletionUI extends QuestionListUI<SentenceCompletionQuestionDTO> {

    private static final long serialVersionUID = 1L;
    private static final String BLANK = "___";

    private final ISentenceCompletionQuestionBO questions;

    /** Interface Segregation: this screen needs only the sentence-completion operations, not the whole facade. */
    public SentenceCompletionUI(ISentenceCompletionQuestionBO questions, IExerciseConfigurationBO exerciseTypes) {
        super("UC-07", ExerciseType.SENTENCE_COMPLETION, exerciseTypes);
        this.questions = questions;
    }

    @Override
    protected List<SentenceCompletionQuestionDTO> loadQuestions(String chapterId) throws BusinessException {
        return questions.getSentenceCompletionQuestions(chapterId);
    }

    @Override
    protected String describe(SentenceCompletionQuestionDTO question) {
        return question.getSentence() + "    [✔ " + question.getModelCompletion() + " + "
                + question.getAlternativeCompletions().size() + " متبادل / alternatives]";
    }

    @Override
    protected String dependentData(SentenceCompletionQuestionDTO question) {
        return question.getAcceptedAnswers().size() + " قابلِ قبول جوابات — accepted answers: "
                + String.join("، ", question.getAcceptedAnswers());
    }

    @Override
    protected boolean deleteQuestion(String questionId, boolean confirmed) throws BusinessException {
        return questions.deleteSentenceCompletionQuestion(questionId, confirmed);
    }

    @Override
    protected void moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        questions.moveSentenceCompletionQuestion(chapterId, questionId, up);
    }

    @Override
    protected boolean showEditor(final SentenceCompletionQuestionDTO existing) {
        final JTextArea prompt = rtlArea(existing == null ? "" : textOf(existing.getPrompt()), 2);
        final JTextArea sentence = rtlArea(existing == null ? "" : textOf(existing.getSentence()), 3);
        final JTextField model = rtlField(existing == null ? "" : textOf(existing.getModelCompletion()));
        final RowTableEditor alternatives = new RowTableEditor(
                new String[] {"متبادل قابلِ قبول تکمیل — Alternative accepted completion"},
                new Class<?>[] {String.class},
                "متبادل جواب (alternative)");
        if (existing != null) {
            for (String alternative : existing.getAlternativeCompletions()) {
                alternatives.addRow(alternative);
            }
        }

        JButton insertBlank = new JButton("خالی جگہ ڈالیں — Insert " + BLANK);
        insertBlank.setFont(UiStyle.SMALL_FONT);
        insertBlank.addActionListener(e -> {
            sentence.insert(BLANK, sentence.getCaretPosition());
            sentence.requestFocusInWindow();
        });
        JPanel sentenceRow = new JPanel(new BorderLayout(5, 0));
        sentenceRow.add(form(sentence), BorderLayout.CENTER);
        sentenceRow.add(insertBlank, BorderLayout.LINE_END);

        JPanel panel = form(
                "سوال کی ہدایت — Prompt:", prompt,
                "نامکمل جملہ (گم شدہ لفظ کی جگہ " + BLANK + ") — Incomplete sentence (put " + BLANK
                        + " where the missing text goes):", sentenceRow,
                "ماڈل جواب (لازمی) — Model completion (required):", model,
                "متبادل جوابات (اختیاری) — Alternative accepted completions (optional):", alternatives);

        return runEditor(existing == null, panel, () -> {
            List<String> alternativeTexts = alternatives.getFirstColumnTexts();
            if (existing == null) {
                questions.addSentenceCompletionQuestion(chapterId, prompt.getText(), sentence.getText(),
                        model.getText(), alternativeTexts);
            } else {
                questions.updateSentenceCompletionQuestion(existing.getId(), prompt.getText(), sentence.getText(),
                        model.getText(), alternativeTexts,
                        existing.getVersion());   // Iteration 4: optimistic locking
            }
        });
    }
}
