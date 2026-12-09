package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseConfigurationBO;
import edu.persianlearningapp.businesslayer.IPersianTypingQuestionBO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.util.List;

/**
 * Screen for UC-09: Manage Persian-typing questions (administrator).
 * Built on QuestionListUI, so it has the same list, buttons, confirmation and Observer refresh as
 * the four Iteration 2 screens; it only adds its own editor (Template Method idea, Open/Closed).
 * The editor has the prompt, the required model Persian answer and a table of alternative
 * accepted answers. All text fields are right-to-left (NFR-US-02).
 */
public class PersianTypingUI extends QuestionListUI<PersianTypingQuestionDTO> {

    private static final long serialVersionUID = 1L;

    private final IPersianTypingQuestionBO questions;

    /** Interface Segregation: this screen needs only the Persian-typing operations, not the whole facade. */
    public PersianTypingUI(IPersianTypingQuestionBO questions, IExerciseConfigurationBO exerciseTypes) {
        super("UC-09", ExerciseType.PERSIAN_TYPING, exerciseTypes);
        this.questions = questions;
    }

    @Override
    protected List<PersianTypingQuestionDTO> loadQuestions(String chapterId) throws BusinessException {
        return questions.getPersianTypingQuestions(chapterId);
    }

    @Override
    protected String describe(PersianTypingQuestionDTO question) {
        return question.getPrompt() + "  →  " + question.getModelAnswer() + "    [+"
                + question.getAlternativeAnswers().size() + " متبادل / alternatives]";
    }

    @Override
    protected String dependentData(PersianTypingQuestionDTO question) {
        return question.getAcceptedAnswers().size() + " قابلِ قبول جوابات — accepted answers: "
                + String.join("، ", question.getAcceptedAnswers());
    }

    @Override
    protected boolean deleteQuestion(String questionId, boolean confirmed) throws BusinessException {
        return questions.deletePersianTypingQuestion(questionId, confirmed);
    }

    @Override
    protected void moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        questions.movePersianTypingQuestion(chapterId, questionId, up);
    }

    @Override
    protected boolean showEditor(final PersianTypingQuestionDTO existing) {
        final JTextArea prompt = rtlArea(existing == null ? "" : textOf(existing.getPrompt()), 2);
        final JTextArea model = rtlArea(existing == null ? "" : textOf(existing.getModelAnswer()), 2);
        final RowTableEditor alternatives = new RowTableEditor(
                new String[] {"متبادل قابلِ قبول فارسی جواب — Alternative accepted Persian answer"},
                new Class<?>[] {String.class},
                "متبادل جواب (alternative)");
        if (existing != null) {
            for (String alternative : existing.getAlternativeAnswers()) {
                alternatives.addRow(alternative);
            }
        }

        JPanel panel = form(
                "سوال کی ہدایت — Prompt (what the learner must type):", prompt,
                "ماڈل فارسی جواب (لازمی) — Model Persian answer (required):", model,
                "متبادل جوابات (اختیاری) — Alternative accepted answers (optional):", alternatives);

        return runEditor(existing == null, panel, () -> {
            List<String> alternativeTexts = alternatives.getFirstColumnTexts();
            if (existing == null) {
                questions.addPersianTypingQuestion(chapterId, prompt.getText(), model.getText(), alternativeTexts);
            } else {
                questions.updatePersianTypingQuestion(existing.getId(), prompt.getText(), model.getText(),
                        alternativeTexts,
                        existing.getVersion());   // Iteration 4: optimistic locking
            }
        });
    }
}
