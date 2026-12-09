package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.businesslayer.IBusinessFacade;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * Main window. Iteration 3 gives it three modes, chosen on the start screen (HomeUI):
 *   - Administrator: one tab per authoring use case (UC-01 to UC-09);
 *   - Learner: the learner area (LearnerUI, UC-10 to UC-12);
 * and a top bar that always shows the current mode and a Home button to switch.
 * It receives the IBusinessFacade and hands the same facade to every screen.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int CHAPTER_TAB = 0;
    private static final String HOME = "home";
    private static final String ADMINISTRATOR = "administrator";
    private static final String LEARNER = "learner";

    private final IBusinessFacade facade;
    private final ChapterUI chapterUI;
    private final StructureUI structureUI;
    private final ContentUI contentUI;
    private final GlossaryUI glossaryUI;
    private final List<QuestionListUI<?>> questionScreens = new ArrayList<QuestionListUI<?>>();   // Iteration 2 and UC-09
    private final JTabbedPane tabs = new JTabbedPane();
    private final LearnerUI learnerUI;                                                             // Iteration 3

    private final CardLayout modes = new CardLayout();
    private final JPanel modePanel = new JPanel(modes);
    private final JLabel modeLabel = new JLabel();
    private final JButton homeButton = UiStyle.secondaryButton("گھر — Home");

    public MainFrame(IBusinessFacade facade) {
        super("فارسی زبان سیکھنے کی ایپ — Persian Language Learning App");
        this.facade = facade;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 780);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);

        chapterUI = new ChapterUI(facade);
        structureUI = new StructureUI(facade);
        contentUI = new ContentUI(facade);
        glossaryUI = new GlossaryUI(facade);

        // OBSERVER PATTERN: these screens refresh themselves when the business layer reports a change
        facade.addObserver(chapterUI);
        facade.addObserver(contentUI);

        tabs.setFont(UiStyle.SMALL_FONT);
        tabs.addTab("UC-01 ابواب — Chapters", chapterUI);
        tabs.addTab("UC-02 ساخت — Structure", structureUI);
        tabs.addTab("UC-03 مواد — Content", contentUI);
        tabs.addTab("UC-04 لغت — Glossary", glossaryUI);

        // Iteration 2 (and UC-09 in Iteration 3): one tab per question use case. Each screen gets only
        // the BO interfaces it needs (Interface Segregation) - the facade implements all of them.
        // UC-05 (Moiz Tariq)
        addQuestionTab("UC-05 کثیر انتخابی — Multiple Choice", new MultipleChoiceUI(facade, facade));
        // UC-06 (Wabil Rehman)
        addQuestionTab("UC-06 الفاظ ملائیں — Vocabulary Matching", new VocabularyMatchingUI(facade, facade));
        // UC-07 (Haroon Noor)
        addQuestionTab("UC-07 جملہ مکمل کریں — Sentence Completion", new SentenceCompletionUI(facade, facade));
        // UC-08 (Muhammad Ahmed)
        addQuestionTab("UC-08 ترجمہ — Translation", new TranslationUI(facade, facade));
        // UC-09 (Muhammad Ahmed)
        addQuestionTab("UC-09 فارسی ٹائپنگ — Persian Typing", new PersianTypingUI(facade, facade));

        // when a chapter is selected (or deleted), the other tabs show that chapter
        chapterUI.setChapterSelectionListener(this::showChapterInAllTabs);
        // every time a tab is opened it reloads, so it always shows the latest saved data
        tabs.addChangeListener(e -> onTabChanged());

        // Iteration 3: start screen, administrator tabs and learner area as three modes of one window
        learnerUI = new LearnerUI(facade);
        modePanel.add(new HomeUI(this::showAdministrator, this::showLearner), HOME);
        JPanel administrator = new JPanel(new BorderLayout());
        administrator.setBackground(UiStyle.BACKGROUND);
        administrator.add(tabs, BorderLayout.CENTER);
        modePanel.add(administrator, ADMINISTRATOR);
        modePanel.add(learnerUI, LEARNER);

        JPanel root = new JPanel(new BorderLayout());
        root.add(topBar(), BorderLayout.NORTH);
        root.add(modePanel, BorderLayout.CENTER);
        setContentPane(root);
        showHome();
    }

    // ---------------------------------------------------------------- Iteration 4: client of a server

    /** Iteration 4 (WP-03): shows the connection / stale-data bar at the bottom of the window. */
    public void setStatusBar(JComponent statusBar) {
        getContentPane().add(statusBar, BorderLayout.SOUTH);
        revalidate();
    }

    /**
     * Iteration 4 (WP-03): reloads every screen from the server - used by "Refresh" when another client changed
     * data. Screens with unsaved typing are not touched: dialogs are modal, and an exercise in progress stays.
     */
    public void refreshAll() {
        chapterUI.refreshList();
        ChapterDTO selected = chapterUI.getSelectedChapter();
        if (selected != null && tabs.getSelectedIndex() != CHAPTER_TAB) {
            showChapterInAllTabs(selected);
        }
        learnerUI.refreshIfBrowsing();
    }

    // ---------------------------------------------------------------- modes

    void showHome() {
        modes.show(modePanel, HOME);
        modeLabel.setText("خوش آمدید — Welcome");
        homeButton.setVisible(false);
    }

    void showAdministrator() {
        modes.show(modePanel, ADMINISTRATOR);
        modeLabel.setText("منتظم — Administrator");
        homeButton.setVisible(true);
        tabs.setSelectedIndex(CHAPTER_TAB);
    }

    void showLearner() {
        modes.show(modePanel, LEARNER);
        modeLabel.setText("طالب علم — Learner");
        homeButton.setVisible(true);
        learnerUI.showChapterList();
    }

    private JPanel topBar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setBackground(UiStyle.TOP_BAR);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        JLabel name = UiStyle.label("فارسی زبان سیکھیں  ·  Persian Language Learning", UiStyle.TITLE_FONT, Color.WHITE);
        bar.add(name, BorderLayout.LINE_START);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.TRAILING, 12, 0));
        right.setOpaque(false);
        modeLabel.setFont(UiStyle.SMALL_FONT.deriveFont(Font.BOLD));
        modeLabel.setForeground(UiStyle.HEADER_SUBTITLE);
        homeButton.addActionListener(e -> showHome());
        homeButton.setToolTipText("کردار بدلیں — Change role");
        right.add(modeLabel);
        right.add(homeButton);
        bar.add(right, BorderLayout.LINE_END);
        return bar;
    }

    // ---------------------------------------------------------------- administrator tabs

    /** Adds the screen of one question use case as its own tab and lets it observe the facade. */
    private void addQuestionTab(String title, QuestionListUI<?> screen) {
        questionScreens.add(screen);
        facade.addObserver(screen);
        tabs.addTab(title, screen);
    }

    private void showChapterInAllTabs(ChapterDTO chapter) {
        String id = (chapter == null) ? null : chapter.getId();
        String title = (chapter == null) ? null : chapter.getTitle();
        structureUI.loadChapter(id);
        contentUI.loadChapter(id);
        glossaryUI.loadChapter(id);
        for (QuestionListUI<?> screen : questionScreens) {
            screen.loadChapter(id, title);
        }
    }

    private void onTabChanged() {
        int index = tabs.getSelectedIndex();
        if (index == CHAPTER_TAB) {
            return;
        }
        ChapterDTO selected = chapterUI.getSelectedChapter();
        if (selected == null) {
            JOptionPane.showMessageDialog(this,
                    "براہ کرم پہلے 'ابواب' ٹیب میں ایک باب منتخب کریں۔\n"
                    + "(Please select a chapter in the Chapters tab first.)",
                    "باب منتخب کریں — Select a Chapter", JOptionPane.INFORMATION_MESSAGE);
            tabs.setSelectedIndex(CHAPTER_TAB);
            return;
        }
        showChapterInAllTabs(selected);
    }
}
