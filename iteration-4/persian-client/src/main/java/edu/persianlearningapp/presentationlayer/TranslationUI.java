package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseConfigurationBO;
import edu.persianlearningapp.businesslayer.ITranslationQuestionBO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.TranslationQuestionDTO;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.util.List;

/**
 * Screen for UC-08: Manage translation questions.
 * The editor has a prompt, the source text, the model translation and a table of
 * alternative accepted translations. All text fields are right-to-left (NFR-US-02).
 */
public class TranslationUI extends QuestionListUI<TranslationQuestionDTO> {

    private static final long serialVersionUID = 1L;

    private final ITranslationQuestionBO questions;

    /** Interface Segregation: this screen needs only the translation operations, not the whole facade. */
    public TranslationUI(ITranslationQuestionBO questions, IExerciseConfigurationBO exerciseTypes) {
        super("UC-08", ExerciseType.TRANSLATION, exerciseTypes);
        this.questions = questions;
    }

    @Override
    protected List<TranslationQuestionDTO> loadQuestions(String chapterId) throws BusinessException {
        return questions.getTranslationQuestions(chapterId);
    }

    @Override
    protected String describe(TranslationQuestionDTO question) {
        return question.getSourceText() + "  →  " + question.getModelTranslation() + "    [+"
                + question.getAlternativeTranslations().size() + " متبادل / alternatives]";
    }

    @Override
    protected String dependentData(TranslationQuestionDTO question) {
        return question.getAcceptedAnswers().size() + " قابلِ قبول ترجمے — accepted translations: "
                + String.join("، ", question.getAcceptedAnswers());
    }

    @Override
    protected boolean deleteQuestion(String questionId, boolean confirmed) throws BusinessException {
        return questions.deleteTranslationQuestion(questionId, confirmed);
    }

    @Override
    protected void moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        questions.moveTranslationQuestion(chapterId, questionId, up);
    }

    @Override
    protected boolean showEditor(final TranslationQuestionDTO existing) {
        final JTextArea prompt = rtlArea(existing == null ? "" : textOf(existing.getPrompt()), 2);
        final JTextArea source = rtlArea(existing == null ? "" : textOf(existing.getSourceText()), 3);
        final JTextArea model = rtlArea(existing == null ? "" : textOf(existing.getModelTranslation()), 2);
        final RowTableEditor alternatives = new RowTableEditor(
                new String[] {"متبادل قابلِ قبول ترجمہ — Alternative accepted translation"},
                new Class<?>[] {String.class},
                "متبادل ترجمہ (alternative)");
        if (existing != null) {
            for (String alternative : existing.getAlternativeTranslations()) {
                alternatives.addRow(alternative);
            }
        }

        JPanel panel = form(
                "سوال کی ہدایت — Prompt:", prompt,
                "ترجمے کے لیے متن — Source text:", source,
                "ماڈل ترجمہ (لازمی) — Model translation (required):", model,
                "متبادل ترجمے (اختیاری) — Alternative accepted translations (optional):", alternatives);

        return runEditor(existing == null, panel, () -> {
            List<String> alternativeTexts = alternatives.getFirstColumnTexts();
            if (existing == null) {
                questions.addTranslationQuestion(chapterId, prompt.getText(), source.getText(),
                        model.getText(), alternativeTexts);
            } else {
                questions.updateTranslationQuestion(existing.getId(), prompt.getText(), source.getText(),
                        model.getText(), alternativeTexts,
                        existing.getVersion());   // Iteration 4: optimistic locking
            }
        });
    }
}
