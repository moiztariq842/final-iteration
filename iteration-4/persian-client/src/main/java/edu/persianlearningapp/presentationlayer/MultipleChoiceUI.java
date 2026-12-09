package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseConfigurationBO;
import edu.persianlearningapp.businesslayer.IMultipleChoiceQuestionBO;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for UC-05: Manage multiple-choice questions.
 * The editor has a prompt and a table of options; the "Correct" tick box belongs to
 * each option, so moving or editing options never changes which one is correct (FR-MC-05).
 */
public class MultipleChoiceUI extends QuestionListUI<MultipleChoiceQuestionDTO> {

    private static final long serialVersionUID = 1L;

    private final IMultipleChoiceQuestionBO questions;

    /** Interface Segregation: this screen needs only the multiple-choice operations, not the whole facade. */
    public MultipleChoiceUI(IMultipleChoiceQuestionBO questions, IExerciseConfigurationBO exerciseTypes) {
        super("UC-05", ExerciseType.MULTIPLE_CHOICE, exerciseTypes);
        this.questions = questions;
    }

    @Override
    protected List<MultipleChoiceQuestionDTO> loadQuestions(String chapterId) throws BusinessException {
        return questions.getMultipleChoiceQuestions(chapterId);
    }

    @Override
    protected String describe(MultipleChoiceQuestionDTO question) {
        AnswerOptionDTO correct = question.getCorrectOption();
        return question.getPrompt() + "    [" + question.getOptions().size() + " آپشن / options, ✔ "
                + (correct == null ? "-" : correct.getText()) + "]";
    }

    @Override
    protected String dependentData(MultipleChoiceQuestionDTO question) {
        List<String> texts = new ArrayList<String>();
        for (AnswerOptionDTO option : question.getOptions()) {
            texts.add(option.getText());
        }
        return question.getOptions().size() + " آپشن — options: " + String.join("، ", texts);
    }

    @Override
    protected boolean deleteQuestion(String questionId, boolean confirmed) throws BusinessException {
        return questions.deleteMultipleChoiceQuestion(questionId, confirmed);
    }

    @Override
    protected void moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException {
        questions.moveMultipleChoiceQuestion(chapterId, questionId, up);
    }

    @Override
    protected boolean showEditor(final MultipleChoiceQuestionDTO existing) {
        final JTextArea prompt = rtlArea(existing == null ? "" : textOf(existing.getPrompt()), 2);
        final RowTableEditor options = new RowTableEditor(
                new String[] {"درست — Correct", "آپشن — Option"},
                new Class<?>[] {Boolean.class, String.class},
                "آپشن (option)");
        if (existing == null) {
            options.addRow(Boolean.FALSE, "");
            options.addRow(Boolean.FALSE, "");
        } else {
            for (AnswerOptionDTO option : existing.getOptions()) {
                options.addRowWithId(option.getId(), option.isCorrect(), option.getText());
            }
        }
        JPanel panel = form(
                "سوال کی ہدایت — Prompt:", prompt,
                "جوابات (کم از کم دو، صرف ایک درست) — Options (at least two, tick exactly one correct):", options);

        return runEditor(existing == null, panel, () -> {
            List<AnswerOptionDTO> list = new ArrayList<AnswerOptionDTO>();
            for (Object[] row : options.getRows()) {
                list.add(new AnswerOptionDTO((String) row[2], (String) row[1], Boolean.TRUE.equals(row[0])));
            }
            if (existing == null) {
                questions.addMultipleChoiceQuestion(chapterId, prompt.getText(), list);
            } else {
                questions.updateMultipleChoiceQuestion(existing.getId(), prompt.getText(), list,
                        existing.getVersion());   // Iteration 4: optimistic locking
            }
        });
    }
}
