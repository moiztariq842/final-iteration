package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IResultFeedbackBO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.FeedbackItemDTO;
import edu.persianlearningapp.dto.FeedbackRowDTO;
import edu.persianlearningapp.dto.ResultFeedbackDTO;
import edu.persianlearningapp.dto.ResultStatus;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * UC-12 screen (learner): results and corrective feedback.
 *
 *   - the overall score in large type with a short encouraging message (FR-RF-01);
 *   - a summary of correct / partly correct / incorrect / similarity-based / not answered questions;
 *   - one card per question: its type, score and status badge, the learner's answer and the model
 *     answer (FR-RF-02, FR-RF-03), correct and wrong pairs marked with words AND colour (FR-RF-04),
 *     and for translation and Persian typing the similarity measure with a note that it is not a
 *     final judgement of meaning (FR-RF-05, FR-TE-09);
 *   - unanswered questions are shown as "Not answered", never as wrong (FR-RF-06);
 *   - buttons back to the chapter or the chapter list, or to try the exercise again (FR-RF-07).
 * All texts and numbers come ready-made from IResultFeedbackBO; this screen only lays them out.
 */
public class ResultUI extends JPanel {

    private static final long serialVersionUID = 1L;

    private final IResultFeedbackBO feedbackBO;
    private final LearnerNavigator navigator;
    private final JLabel title = new JLabel(" ");
    private final JLabel subtitle = new JLabel(" ");
    private final VerticalListPanel body = new VerticalListPanel();
    private ResultFeedbackDTO feedback;

    public ResultUI(IResultFeedbackBO feedbackBO, LearnerNavigator navigator) {
        super(new BorderLayout());
        this.feedbackBO = feedbackBO;
        this.navigator = navigator;
        setBackground(UiStyle.BACKGROUND);
        add(UiStyle.header(title, subtitle), BorderLayout.NORTH);
        add(body.inScrollPane(), BorderLayout.CENTER);

        JPanel bottom = UiStyle.clear(new BorderLayout());
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 24, 14, 24));
        JButton chapters = UiStyle.secondaryButton("← تمام ابواب — All chapters");
        chapters.addActionListener(e -> navigator.showChapterList());
        JButton again = UiStyle.secondaryButton("دوبارہ کوشش کریں — Try again");
        again.addActionListener(e -> tryAgain());
        JButton back = UiStyle.primaryButton("باب پر واپس — Back to chapter");
        back.addActionListener(e -> backToChapter());
        JPanel right = UiStyle.clear(new FlowLayout(FlowLayout.TRAILING, UiStyle.GAP, 0));
        right.add(again);
        right.add(back);
        bottom.add(chapters, BorderLayout.LINE_START);
        bottom.add(right, BorderLayout.LINE_END);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Shows the evaluated attempt (UC-12 main flow steps 1 to 4). */
    public void show(ExerciseResultDTO result) {
        body.removeAll();
        try {
            feedback = feedbackBO.buildFeedback(result);
            title.setText("نتیجہ — Result: " + feedback.getChapterTitle());
            subtitle.setText("ہر سوال کا ماڈل جواب نیچے دیکھیں  —  the model answer of every question is shown below");
            body.add(summaryCard(feedback));
            for (FeedbackRowDTO row : feedback.getRows()) {
                body.add(Box.createVerticalStrut(UiStyle.GAP));
                body.add(questionCard(row));
            }
        } catch (BusinessException e) {
            feedback = null;                                                       // BR-16: nothing partial
            title.setText("نتیجہ دستیاب نہیں — No result available");
            subtitle.setText(" ");
            JPanel card = UiStyle.card();
            card.add(UiStyle.readingText(e.getMessage(), UiStyle.TEXT_FONT), BorderLayout.CENTER);
            body.add(card);
        }
        body.revalidate();
        body.repaint();
    }

    ResultFeedbackDTO getFeedback() {
        return feedback;
    }

    void backToChapter() {
        if (feedback != null) {
            navigator.showChapter(feedback.getChapterId());                        // FR-RF-07
        } else {
            navigator.showChapterList();
        }
    }

    void tryAgain() {
        if (feedback != null) {
            navigator.showExercise(feedback.getChapterId());
        }
    }

    // ---------------------------------------------------------------- cards

    private JComponent summaryCard(ResultFeedbackDTO result) {
        JPanel card = UiStyle.card();
        card.setAlignmentX(LEFT_ALIGNMENT);
        JPanel score = UiStyle.clear(null);
        score.setLayout(new BoxLayout(score, BoxLayout.Y_AXIS));
        score.add(UiStyle.label("کل نمبر — Overall score", UiStyle.SMALL_FONT.deriveFont(Font.BOLD), UiStyle.MUTED_TEXT));
        score.add(UiStyle.label(result.getOverallScoreText(), UiStyle.SCORE_FONT, colourForScore(result.getOverallScore())));
        for (String part : result.getMessage().split(" — ")) {                   // Urdu line, then English line
            score.add(UiStyle.label(part, UiStyle.TEXT_FONT, UiStyle.TEXT));
        }
        card.add(score, BorderLayout.CENTER);

        JPanel counts = UiStyle.clear(new GridLayout(0, 1, 0, 6));
        counts.add(countBadge(result.getCorrectCount(), ResultStatus.CORRECT));
        counts.add(countBadge(result.getPartlyCorrectCount(), ResultStatus.PARTLY_CORRECT));
        counts.add(countBadge(result.getIncorrectCount(), ResultStatus.INCORRECT));
        counts.add(countBadge(result.getSimilarityCount(), ResultStatus.SIMILARITY));
        counts.add(countBadge(result.getUnansweredCount(), ResultStatus.UNANSWERED));
        card.add(counts, BorderLayout.LINE_END);
        return card;
    }

    private JComponent questionCard(FeedbackRowDTO row) {
        JPanel card = UiStyle.card();
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, foreground(row.getStatus())), UiStyle.cardBorder(16)));

        JPanel heading = UiStyle.clear(new BorderLayout(10, 0));
        heading.add(UiStyle.label("سوال " + row.getNumber() + " — Question " + row.getNumber() + "  ·  " + row.getTypeLabel(),
                UiStyle.SUBHEADING_FONT, UiStyle.TEXT), BorderLayout.CENTER);
        JPanel tags = UiStyle.clear(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        tags.add(UiStyle.badge(row.getStatusLabel(), foreground(row.getStatus()), background(row.getStatus())));
        tags.add(UiStyle.badge(row.getScoreText(), UiStyle.BACKGROUND, foreground(row.getStatus())));
        heading.add(tags, BorderLayout.LINE_END);
        card.add(heading, BorderLayout.NORTH);

        JPanel lines = UiStyle.clear(null);
        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.add(line("سوال — Prompt", row.getPrompt(), UiStyle.TEXT));
        lines.add(line("آپ کا جواب — Your answer", row.getLearnerAnswerText(),
                row.getStatus() == ResultStatus.UNANSWERED ? UiStyle.MUTED_TEXT : UiStyle.TEXT));
        lines.add(line("ماڈل جواب — Model answer", row.getModelAnswerText(), UiStyle.SUCCESS_COLOR));
        if (row.isSimilarityBased()) {
            lines.add(line("مشابہت کی قسم — Similarity type", row.getSimilarityLabel()
                    + "  ·  یہ اندازہ ہے، معنی کا حتمی فیصلہ نہیں — an estimate, not a final judgement of meaning",
                    UiStyle.INFO_DARK));
        }
        for (FeedbackItemDTO item : row.getDetails()) {
            lines.add(line(item.isCorrect() ? "✓" : "✗", item.getText(),
                    item.isCorrect() ? UiStyle.SUCCESS_COLOR : UiStyle.ERROR_COLOR));
        }
        card.add(lines, BorderLayout.CENTER);
        card.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return card;
    }

    private static JComponent line(String caption, String text, Color colour) {
        JPanel line = UiStyle.clear(new BorderLayout(10, 0));
        line.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JLabel label = UiStyle.label(caption + ":", UiStyle.SMALL_FONT.deriveFont(Font.BOLD), UiStyle.MUTED_TEXT);
        label.setVerticalAlignment(JLabel.TOP);
        line.add(label, BorderLayout.LINE_START);
        javax.swing.JTextArea value = UiStyle.readingText(text, UiStyle.TEXT_FONT.deriveFont(18f));
        value.setForeground(colour);
        line.add(value, BorderLayout.CENTER);
        line.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        line.setAlignmentX(LEFT_ALIGNMENT);
        return line;
    }

    private static JLabel countBadge(int count, ResultStatus status) {
        JLabel badge = UiStyle.badge(count + "  " + status.getDisplayLabel(), foreground(status), background(status));
        badge.setHorizontalAlignment(JLabel.LEADING);
        return badge;
    }

    private static Color colourForScore(double score) {
        return score >= 70.0 ? UiStyle.SUCCESS_COLOR : score >= 50.0 ? UiStyle.INFO_COLOR : UiStyle.ERROR_COLOR;
    }

    /** Status colour - always shown together with the status words (not colour alone). */
    static Color foreground(ResultStatus status) {
        switch (status) {
            case CORRECT:
                return UiStyle.SUCCESS_COLOR;
            case PARTLY_CORRECT:
                return UiStyle.INFO_COLOR;
            case INCORRECT:
                return UiStyle.ERROR_COLOR;
            case SIMILARITY:
                return UiStyle.INFO_DARK;
            default:
                return UiStyle.MUTED_TEXT;
        }
    }

    private static Color background(ResultStatus status) {
        switch (status) {
            case CORRECT:
                return UiStyle.SUCCESS_LIGHT;
            case PARTLY_CORRECT:
                return UiStyle.WARNING_LIGHT;
            case INCORRECT:
                return UiStyle.ERROR_LIGHT;
            case SIMILARITY:
                return UiStyle.INFO_LIGHT;
            default:
                return UiStyle.BACKGROUND;
        }
    }
}
