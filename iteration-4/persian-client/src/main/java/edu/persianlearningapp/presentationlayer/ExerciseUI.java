package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.exercise.IExerciseAttemptBO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ResponseDTO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * UC-11 screen (learner): attempt a chapter exercise.
 *
 * One question at a time, in the saved order (FR-EA-02), with:
 *   - a numbered question strip that shows which questions are answered and jumps to any of them,
 *     plus "Question 3 of 8 · Answered 5 of 8" and a progress bar (NFR-US-05);
 *   - the answer area for the question's type, made by ResponseEditorFactory (FR-EA-03 to FR-EA-05);
 *   - Previous / Next / Submit. Every move saves the current answer first, so nothing is lost while
 *     moving around (FR-EA-06, NFR-RL-04);
 *   - Submit asks for confirmation and names unanswered questions (FR-EA-08, FR-EA-09); returning
 *     keeps every answer (FR-EA-10). The confirmed result goes to UC-12 through the navigator.
 * All rules (state, evaluation) are in the business layer; this screen only shows and collects.
 * Iteration 4: the attempt is kept by the client's ExerciseAttemptBO and evaluated by the server; when the
 * reply to a submission is lost, the screen says the outcome is unknown and keeps every answer.
 */
public class ExerciseUI extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Iteration 4: shown when the submission was sent but its result never came back. */
    static final String OUTCOME_UNKNOWN =
            "سرور کا جواب نہیں آیا، اس لیے معلوم نہیں کہ جوابات جانچے گئے یا نہیں۔ آپ کے تمام جوابات محفوظ ہیں — دوبارہ 'جمع کرائیں' دبائیں۔\n"
            + "(No reply from the server, so the outcome of this submission is unknown. All your answers are kept"
            + " - press Submit to send them again.)";

    private final IExerciseAttemptBO attempts;
    private final LearnerNavigator navigator;
    private final SubmissionPrompt prompt;
    private final ResponseEditorFactory editorFactory = new ResponseEditorFactory();

    private final JLabel title = new JLabel(" ");
    private final JLabel subtitle = new JLabel(" ");
    private final JPanel strip = UiStyle.clear(new FlowLayout(FlowLayout.LEADING, 6, 6));
    private final JProgressBar progress = new JProgressBar();
    private final VerticalListPanel body = new VerticalListPanel();
    private final JLabel message = UiStyle.label(" ", UiStyle.SMALL_FONT, UiStyle.ERROR_COLOR);
    private final JButton previousButton = UiStyle.secondaryButton("→ پچھلا — Previous");
    private final JButton nextButton = UiStyle.secondaryButton("اگلا — Next ←");
    private final JButton submitButton = UiStyle.primaryButton("جمع کرائیں — Submit");

    private final Map<String, ResponseEditor> editors = new LinkedHashMap<String, ResponseEditor>();
    private List<ExerciseQuestionViewDTO> questions = new ArrayList<ExerciseQuestionViewDTO>();
    private String chapterId;
    private int current = -1;

    public ExerciseUI(IExerciseAttemptBO attempts, LearnerNavigator navigator) {
        this(attempts, navigator, new DialogSubmissionPrompt());
    }

    /** The prompt is injected so the screen can be tested without dialogs. */
    ExerciseUI(IExerciseAttemptBO attempts, LearnerNavigator navigator, SubmissionPrompt prompt) {
        super(new BorderLayout());
        this.attempts = attempts;
        this.navigator = navigator;
        this.prompt = prompt;
        setBackground(UiStyle.BACKGROUND);

        JPanel top = UiStyle.clear(new BorderLayout());
        top.add(UiStyle.header(title, subtitle), BorderLayout.NORTH);
        JPanel stripBar = new JPanel(new BorderLayout(10, 0));
        stripBar.setBackground(UiStyle.SURFACE);
        stripBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiStyle.BORDER), BorderFactory.createEmptyBorder(4, 18, 4, 18)));
        stripBar.add(UiStyle.label("سوالات — Questions", UiStyle.SMALL_FONT.deriveFont(Font.BOLD), UiStyle.MUTED_TEXT),
                BorderLayout.LINE_START);
        stripBar.add(strip, BorderLayout.CENTER);
        progress.setForeground(UiStyle.PRIMARY);
        progress.setPreferredSize(new Dimension(180, 12));
        progress.setBorderPainted(false);
        progress.setBackground(UiStyle.PRIMARY_LIGHT);
        UiStyle.setAccessibleName(progress, "Answered questions");
        JPanel progressHolder = UiStyle.clear(new java.awt.GridBagLayout());       // keeps the bar thin
        progressHolder.add(progress);
        stripBar.add(progressHolder, BorderLayout.LINE_END);
        top.add(stripBar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(body.inScrollPane(), BorderLayout.CENTER);

        JPanel bottom = UiStyle.clear(new BorderLayout());
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 24, 14, 24));
        JButton leave = UiStyle.secondaryButton("مشق چھوڑیں — Leave exercise");
        leave.addActionListener(e -> leave());
        previousButton.addActionListener(e -> previous());
        nextButton.addActionListener(e -> next());
        submitButton.addActionListener(e -> submit());
        JPanel moves = UiStyle.clear(new FlowLayout(FlowLayout.TRAILING, UiStyle.GAP, 0));
        moves.add(previousButton);
        moves.add(nextButton);
        moves.add(submitButton);
        bottom.add(leave, BorderLayout.LINE_START);
        bottom.add(message, BorderLayout.CENTER);
        bottom.add(moves, BorderLayout.LINE_END);
        message.setHorizontalAlignment(JLabel.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Starts a fresh attempt at the chapter's exercise (FR-EA-01, FR-EA-02). */
    public void start(String newChapterId) {
        this.chapterId = newChapterId;
        editors.clear();
        message.setText(" ");
        try {
            questions = attempts.startAttempt(newChapterId);
            title.setText("مشق: " + attempts.getAttemptChapterTitle());
            for (ExerciseQuestionViewDTO question : questions) {
                editors.put(question.getId(), editorFactory.create(question));
            }
            current = -1;
            show(0);
        } catch (BusinessException e) {
            couldNotStart(e.getMessage());
        } catch (RemoteAccessException e) {                                        // Iteration 4: server unreachable
            couldNotStart("سرور سے رابطہ نہیں ہو سکا، اس لیے مشق شروع نہیں ہو سکی۔ دوبارہ کوشش کریں۔\n"
                    + "(The server could not be reached, so the exercise could not start. Please try again.)");
        }
    }

    // ---------------------------------------------------------------- navigation

    void next() {
        if (current < questions.size() - 1) {
            show(current + 1);
        }
    }

    void previous() {
        if (current > 0) {
            show(current - 1);
        }
    }

    /** FR-EA-06: saves the shown answer, then shows question number index + 1. */
    void show(int index) {
        if (!saveCurrentAnswer()) {
            return;
        }
        try {
            attempts.moveToQuestion(index);
            current = index;
        } catch (BusinessException e) {
            message.setText(e.getMessage());
            return;
        }
        ExerciseQuestionViewDTO question = questions.get(current);
        body.removeAll();
        JPanel card = UiStyle.card();
        JPanel heading = UiStyle.clear(new BorderLayout(10, 0));
        heading.add(UiStyle.badge(question.getExerciseType().getDisplayLabel(), UiStyle.ACCENT_TEXT, UiStyle.PRIMARY_LIGHT),
                BorderLayout.LINE_END);
        heading.add(UiStyle.label("سوال " + (current + 1) + " — Question " + (current + 1),
                UiStyle.SUBHEADING_FONT, UiStyle.TEXT), BorderLayout.LINE_START);
        JPanel top = UiStyle.clear(new BorderLayout(0, 10));
        top.add(heading, BorderLayout.NORTH);
        top.add(UiStyle.readingText(question.getPrompt(), UiStyle.READING_FONT), BorderLayout.CENTER);
        card.add(top, BorderLayout.NORTH);
        ResponseEditor editor = editors.get(question.getId());
        editor.showResponse(savedResponse(question.getId()));
        card.add(editor.getComponent(), BorderLayout.CENTER);
        card.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        card.setAlignmentX(LEFT_ALIGNMENT);
        body.add(card);
        body.revalidate();
        body.repaint();
        message.setText(" ");
        refreshProgress();
    }

    // ---------------------------------------------------------------- submission

    /** FR-EA-07 to FR-EA-10. */
    void submit() {
        if (questions.isEmpty() || !saveCurrentAnswer()) {
            return;
        }
        try {
            List<ExerciseQuestionViewDTO> unanswered = attempts.requestSubmission();
            List<Integer> numbers = new ArrayList<Integer>();
            for (ExerciseQuestionViewDTO question : unanswered) {
                numbers.add(questions.indexOf(question) + 1);
            }
            if (!prompt.confirmSubmission(this, numbers)) {
                attempts.cancelSubmission();                                       // FR-EA-10, BR-14
                if (!numbers.isEmpty()) {
                    show(numbers.get(0) - 1);                                      // go to the first unanswered
                }
                return;
            }
            ExerciseResultDTO result = attempts.confirmSubmission();
            navigator.showResult(result);
        } catch (BusinessException e) {
            message.setText(asHtml(e.getMessage()));                            // BR-16: no partial result
            refreshProgress();
        } catch (RemoteAccessException e) {
            // Iteration 4: the answers were sent but no reply came. Keep every answer, do NOT send them again by
            // ourselves - the learner can press Submit again (the attempt is in the OUTCOME_UNKNOWN state).
            message.setText(asHtml(OUTCOME_UNKNOWN));
            refreshProgress();
        }
    }

    private void couldNotStart(String text) {
        questions = new ArrayList<ExerciseQuestionViewDTO>();
        current = -1;
        title.setText("مشق شروع نہیں ہو سکی — The exercise could not start");
        showMessageOnly(text);
    }

    void leave() {
        if (prompt.confirmLeave(this)) {
            navigator.showChapter(chapterId);
        }
    }

    // ---------------------------------------------------------------- for tests and the strip

    int getCurrentIndex() {
        return current;
    }

    int getQuestionCount() {
        return questions.size();
    }

    ResponseEditor currentEditor() {
        return current < 0 ? null : editors.get(questions.get(current).getId());
    }

    String getSubtitleText() {
        return subtitle.getText();
    }

    String getMessageText() {
        return message.getText();
    }

    // ---------------------------------------------------------------- helpers

    private boolean saveCurrentAnswer() {
        if (current < 0 || current >= questions.size()) {
            return true;
        }
        try {
            attempts.saveResponse(editors.get(questions.get(current).getId()).getResponse());
            return true;
        } catch (BusinessException e) {
            message.setText(asHtml(e.getMessage()));
            return false;
        }
    }

    private ResponseDTO savedResponse(String questionId) {
        try {
            return attempts.getResponse(questionId);
        } catch (BusinessException e) {
            return null;
        }
    }

    /** NFR-US-05: position, answered count and the numbered strip. */
    private void refreshProgress() {
        int answered = 0;
        strip.removeAll();
        for (int i = 0; i < questions.size(); i++) {
            ExerciseQuestionViewDTO question = questions.get(i);
            boolean isAnswered = editors.get(question.getId()).getResponse().isAnswered();
            if (isAnswered) {
                answered++;
            }
            strip.add(stripButton(i, isAnswered));
        }
        subtitle.setText("سوال " + (current + 1) + " از " + questions.size() + "  ·  جواب دیے: " + answered
                + "  —  Question " + (current + 1) + " of " + questions.size() + "  ·  Answered " + answered
                + " of " + questions.size());
        progress.setMaximum(Math.max(1, questions.size()));
        progress.setValue(answered);
        previousButton.setEnabled(current > 0);
        nextButton.setEnabled(current < questions.size() - 1);
        submitButton.setEnabled(!questions.isEmpty());
        strip.revalidate();
        strip.repaint();
    }

    private JButton stripButton(final int index, boolean answered) {
        JButton button = answered ? UiStyle.primaryButton(String.valueOf(index + 1))
                : UiStyle.secondaryButton(String.valueOf(index + 1));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(index == current ? UiStyle.TEXT : UiStyle.BORDER, index == current ? 2 : 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        String state = answered ? "جواب دیا گیا — answered" : "جواب باقی — not answered";
        button.setToolTipText("سوال " + (index + 1) + " — Question " + (index + 1) + ": " + state);
        UiStyle.setAccessibleName(button, "Question " + (index + 1) + ", " + (answered ? "answered" : "not answered"));
        button.addActionListener(e -> show(index));
        return button;
    }

    private void showMessageOnly(String text) {
        body.removeAll();
        JPanel card = UiStyle.card();
        card.add(UiStyle.readingText(text, UiStyle.TEXT_FONT), BorderLayout.CENTER);
        body.add(card);
        body.revalidate();
        body.repaint();
        strip.removeAll();
        subtitle.setText(" ");
        progress.setValue(0);
        previousButton.setEnabled(false);
        nextButton.setEnabled(false);
        submitButton.setEnabled(false);
    }

    private static String asHtml(String text) {
        int newline = text.indexOf('\n');
        String first = newline < 0 ? text : text.substring(0, newline);
        String rest = newline < 0 ? "" : text.substring(newline + 1);
        return "<html>" + first + (rest.isEmpty() ? "" : "<br>" + rest) + "</html>";
    }
}
