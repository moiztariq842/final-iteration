package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.ILearnerChapterBO;
import edu.persianlearningapp.dto.ChapterReadingDTO;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dto.ReadingSectionDTO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.util.List;

/**
 * UC-10 screen 2 (learner): reads one chapter.
 *   - "Lesson" tab: every section in the administrator-defined order (FR-LC-03), Persian and Urdu
 *     text right-to-left in a large reading font (FR-LC-04, NFR-US-02);
 *   - "Glossary" tab: the chapter's Persian words and Urdu meanings (FR-LC-05);
 *   - "Start exercise" goes on to UC-11 (FR-LC-06). It is disabled, with the reason shown, when the
 *     chapter has no configured questions (BR-06). "All chapters" goes back.
 */
public class ChapterReaderUI extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ILearnerChapterBO chapters;
    private final LearnerNavigator navigator;
    private final JLabel title = new JLabel(" ");
    private final JLabel subtitle = new JLabel(" ");
    private final VerticalListPanel lesson = new VerticalListPanel();
    private final DefaultTableModel glossaryModel = new DefaultTableModel(
            new Object[] {"فارسی لفظ — Persian word", "اردو معنی — Urdu meaning"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTabbedPane tabs = new JTabbedPane();
    private final JButton startButton = UiStyle.primaryButton("مشق شروع کریں — Start exercise");
    private final JLabel exerciseHint = UiStyle.label(" ", UiStyle.SMALL_FONT, UiStyle.MUTED_TEXT);
    private ChapterReadingDTO current;
    private String openedChapterId;   // Iteration 4: for reload()

    public ChapterReaderUI(ILearnerChapterBO chapters, LearnerNavigator navigator) {
        super(new BorderLayout());
        this.chapters = chapters;
        this.navigator = navigator;
        setBackground(UiStyle.BACKGROUND);
        add(UiStyle.header(title, subtitle), BorderLayout.NORTH);

        JScrollPane lessonScroll = lesson.inScrollPane();

        JTable glossary = new JTable(glossaryModel);
        glossary.setFont(UiStyle.READING_FONT);
        glossary.setRowHeight(36);
        glossary.getTableHeader().setFont(UiStyle.SMALL_FONT.deriveFont(java.awt.Font.BOLD));
        glossary.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JScrollPane glossaryScroll = new JScrollPane(glossary);
        glossaryScroll.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JPanel glossaryCard = UiStyle.clear(new BorderLayout());
        glossaryCard.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        glossaryCard.add(glossaryScroll, BorderLayout.CENTER);

        tabs.setFont(UiStyle.SMALL_FONT.deriveFont(java.awt.Font.BOLD));
        tabs.addTab("سبق — Lesson", lessonScroll);
        tabs.addTab("لغت — Glossary", glossaryCard);
        add(tabs, BorderLayout.CENTER);

        JPanel bottom = UiStyle.clear(new BorderLayout());
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 24, 14, 24));
        JButton back = UiStyle.secondaryButton("← تمام ابواب — All chapters");
        back.addActionListener(e -> navigator.showChapterList());
        startButton.addActionListener(e -> startExercise());
        JPanel right = UiStyle.clear(new FlowLayout(FlowLayout.TRAILING, UiStyle.GAP, 0));
        right.add(exerciseHint);
        right.add(startButton);
        bottom.add(back, BorderLayout.LINE_START);
        bottom.add(right, BorderLayout.LINE_END);
        add(bottom, BorderLayout.SOUTH);
    }

    /** FR-LC-02: shows the chapter; an error (e.g. the chapter was deleted) is explained on screen. */
    public void open(String chapterId) {
        openedChapterId = chapterId;
        lesson.removeAll();
        glossaryModel.setRowCount(0);
        tabs.setSelectedIndex(0);
        try {
            current = chapters.openChapter(chapterId);
            title.setText(current.getTitle());
            subtitle.setText("حصے: " + current.getSections().size() + " · الفاظ: " + current.getGlossary().size()
                    + "  —  Sections: " + current.getSections().size() + " · Glossary words: "
                    + current.getGlossary().size());
            showSections(current);
            for (GlossaryEntryDTO entry : current.getGlossary()) {
                glossaryModel.addRow(new Object[] {entry.getPersianWord(), entry.getUrduMeaning()});
            }
            updateExerciseButton();
        } catch (BusinessException e) {
            current = null;
            title.setText("باب نہیں کھل سکا — The chapter could not be opened");
            subtitle.setText(" ");
            lesson.add(messageCard(e.getMessage()));
            updateExerciseButton();
        }
        lesson.revalidate();
        lesson.repaint();
    }

    /** Iteration 4: opens the same chapter again, to show changes saved on the server meanwhile. */
    public void reload() {
        if (openedChapterId != null) {
            open(openedChapterId);
        }
    }

    ChapterReadingDTO getCurrentChapter() {
        return current;
    }

    boolean isStartExerciseEnabled() {
        return startButton.isEnabled();
    }

    String getExerciseHint() {
        return exerciseHint.getText();
    }

    int getGlossaryRowCount() {
        return glossaryModel.getRowCount();
    }

    /** The section headings in the order they are shown (FR-LC-03). */
    java.util.List<String> getShownSectionHeadings() {
        java.util.List<String> headings = new java.util.ArrayList<String>();
        for (Component section : lesson.getComponents()) {
            if (section instanceof JComponent && ((JComponent) section).getClientProperty("heading") != null) {
                headings.add((String) ((JComponent) section).getClientProperty("heading"));
            }
        }
        return headings;
    }

    void startExercise() {
        if (current != null && current.hasExercise()) {
            navigator.showExercise(current.getChapterId());                              // FR-LC-06
        }
    }

    private void updateExerciseButton() {
        boolean possible = current != null && current.hasExercise();
        startButton.setEnabled(possible);
        if (current == null) {
            exerciseHint.setText(" ");
        } else if (possible) {
            exerciseHint.setText("سوالات: " + current.getExerciseQuestionCount() + "  —  Questions: "
                    + current.getExerciseQuestionCount());
        } else {
            exerciseHint.setText("اس باب میں ابھی کوئی مشق نہیں — This chapter has no exercise yet");   // BR-06
        }
    }

    private void showSections(ChapterReadingDTO chapter) {
        if (chapter.getSections().isEmpty()) {
            lesson.add(messageCard("اس باب کا مواد ابھی تیار نہیں ہوا۔\n(The content of this chapter is not ready yet.)"));
            return;
        }
        for (ReadingSectionDTO section : chapter.getSections()) {
            lesson.add(sectionCard(section, chapter.getGlossary()));
            lesson.add(Box.createVerticalStrut(UiStyle.GAP));
        }
    }

    private JComponent sectionCard(ReadingSectionDTO section, List<GlossaryEntryDTO> glossary) {
        JPanel card = UiStyle.card();
        String heading = section.getType().getDisplayLabel();
        card.putClientProperty("heading", heading);
        JLabel label = UiStyle.label(heading, UiStyle.SUBHEADING_FONT, UiStyle.ACCENT_TEXT);
        label.setHorizontalAlignment(JLabel.RIGHT);
        card.add(label, BorderLayout.NORTH);
        String text;
        if (section.isGlossary()) {
            StringBuilder words = new StringBuilder();
            for (GlossaryEntryDTO entry : glossary) {
                words.append(entry.getPersianWord()).append("  —  ").append(entry.getUrduMeaning()).append('\n');
            }
            text = glossary.isEmpty() ? "اس باب کی لغت ابھی خالی ہے۔ (The glossary of this chapter is empty.)"
                    : words.toString().trim();
        } else {
            text = section.getText();
        }
        card.add(UiStyle.readingText(text, UiStyle.READING_FONT), BorderLayout.CENTER);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private static JComponent messageCard(String message) {
        JPanel card = UiStyle.card();
        card.add(UiStyle.readingText(message, UiStyle.TEXT_FONT), BorderLayout.CENTER);
        return card;
    }
}
