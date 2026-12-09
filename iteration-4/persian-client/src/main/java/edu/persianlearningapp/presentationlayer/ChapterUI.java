package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.businesslayer.LearningEvent;
import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.businesslayer.Observer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.List;

/**
 * Screen for UC-01: Manage chapters (create, list, view, rename, delete).
 * It contains no business rules - every action is sent to the IBusinessFacade.
 * OBSERVER: the chapter list refreshes itself whenever a chapter is added, renamed or deleted.
 */
public class ChapterUI extends JPanel implements Observer {

    private static final long serialVersionUID = 1L;

    /** Called by MainFrame so the other tabs know which chapter is selected. */
    public interface ChapterSelectionListener {
        void chapterSelected(ChapterDTO chapterOrNull);
    }

    private final IBusinessFacade facade;
    private final DefaultListModel<ChapterDTO> listModel = new DefaultListModel<ChapterDTO>();
    private final JList<ChapterDTO> chapterList = new JList<ChapterDTO>(listModel);
    private final JLabel statusLabel = new JLabel(" ");
    private ChapterSelectionListener selectionListener;

    public ChapterUI(IBusinessFacade facade) {
        this.facade = facade;
        buildLayout();
        refreshList();
    }

    public void setChapterSelectionListener(ChapterSelectionListener listener) {
        this.selectionListener = listener;
    }

    public ChapterDTO getSelectedChapter() {
        return chapterList.getSelectedValue();
    }

    /** OBSERVER: a chapter was added, renamed or deleted somewhere - reload the list. */
    @Override
    public void update(LearningEventSource source) {
        LearningEvent.Kind kind = source.getLastEvent().getKind();
        if (kind == LearningEvent.Kind.CHAPTER_ADDED || kind == LearningEvent.Kind.CHAPTER_RENAMED
                || kind == LearningEvent.Kind.CHAPTER_DELETED) {
            refreshList();
        }
    }

    /** FR-CH-03: reloads the chapter list from the business layer, keeping the selection if possible. */
    public void refreshList() {
        ChapterDTO selected = chapterList.getSelectedValue();
        listModel.clear();
        try {
            List<ChapterDTO> chapters = facade.getAllChapters();
            for (ChapterDTO chapter : chapters) {
                listModel.addElement(chapter);
            }
            showInfo("کل ابواب: " + chapters.size() + "  |  Total chapters: " + chapters.size());
            if (selected != null && findInList(selected.getId()) != null) {
                chapterList.setSelectedValue(findInList(selected.getId()), true);
            }
        } catch (BusinessException e) {
            showError(e.getMessage());
        }
    }

    private void buildLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel title = new JLabel("ابواب کا انتظام — Chapter Management — UC-01");
        title.setFont(UiStyle.TITLE_FONT);

        chapterList.setFont(UiStyle.TEXT_FONT);
        chapterList.setFixedCellHeight(34);
        chapterList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chapterList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        chapterList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                ChapterDTO chapter = (ChapterDTO) value;
                setText((index + 1) + ". " + chapter.getTitle());
                return this;
            }
        });
        chapterList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && selectionListener != null) {
                selectionListener.chapterSelected(chapterList.getSelectedValue());
            }
        });

        JScrollPane scroll = new JScrollPane(chapterList);
        scroll.setBorder(BorderFactory.createTitledBorder("محفوظ ابواب — Saved Chapters"));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        buttons.add(button("نیا باب — New Chapter", e -> createChapter()));
        buttons.add(button("کھولیں — View", e -> viewChapter()));
        buttons.add(button("نام تبدیل کریں — Rename", e -> renameChapter()));
        buttons.add(button("حذف کریں — Delete", e -> deleteChapter()));
        buttons.add(button("تازہ کریں — Refresh", e -> refreshList()));

        statusLabel.setFont(UiStyle.SMALL_FONT);
        JPanel south = new JPanel(new BorderLayout());
        south.add(buttons, BorderLayout.NORTH);
        south.add(statusLabel, BorderLayout.SOUTH);

        add(title, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    private void createChapter() {
        String typed = "";
        while (true) {
            typed = askTitle("نیا باب بنائیں — Create Chapter", typed);
            if (typed == null) {
                return; // cancelled
            }
            try {
                ChapterDTO created = facade.createChapter(typed);   // the list refreshes itself (observer)
                chapterList.setSelectedValue(findInList(created.getId()), true);
                showSuccess("باب محفوظ ہو گیا — Chapter created.");
                return;
            } catch (BusinessException e) {
                showError(e.getMessage()); // dialog opens again with the typed text (BR-07)
            }
        }
    }

    private void viewChapter() {
        ChapterDTO selected = getSelectedChapter();
        if (selected == null) {
            showError("براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
            return;
        }
        try {
            ChapterDTO chapter = facade.getChapter(selected.getId());
            int components = facade.getChapterStructure(chapter.getId()).size();
            int words = facade.getGlossaryEntries(chapter.getId()).size();
            boolean complete = facade.isChapterComplete(chapter.getId());
            JOptionPane.showMessageDialog(this,
                    "عنوان (Title): " + chapter.getTitle()
                    + "\nحصے (Components): " + components
                    + "\nلغت کے الفاظ (Glossary words): " + words
                    + "\nحالت (Status): " + (complete ? "مکمل — Complete" : "نامکمل — Incomplete"),
                    "باب — Chapter", JOptionPane.INFORMATION_MESSAGE);
        } catch (BusinessException e) {
            showError(e.getMessage());
        }
    }

    private void renameChapter() {
        ChapterDTO selected = getSelectedChapter();
        if (selected == null) {
            showError("براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
            return;
        }
        String typed = selected.getTitle();
        while (true) {
            typed = askTitle("عنوان تبدیل کریں — Rename Chapter", typed);
            if (typed == null) {
                return;
            }
            try {
                // Iteration 4: sends the version this screen loaded; another client's newer save makes it fail
                facade.renameChapter(selected.getId(), typed, selected.getVersion());   // list refreshes (observer)
                chapterList.setSelectedValue(findInList(selected.getId()), true);
                showSuccess("عنوان تبدیل ہو گیا — Chapter renamed.");
                return;
            } catch (BusinessException e) {
                showError(e.getMessage());
                if (e.getKind() == BusinessException.Kind.CONFLICT) {
                    refreshList();                                    // show the other client's version
                    return;
                }
            }
        }
    }

    private void deleteChapter() {
        ChapterDTO selected = getSelectedChapter();
        if (selected == null) {
            showError("براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
            return;
        }
        // BR-04, BR-05: confirmation that names everything deleted with the chapter
        int answer = JOptionPane.showConfirmDialog(this,
                "کیا آپ واقعی باب \"" + selected.getTitle() + "\" حذف کرنا چاہتے ہیں؟\n"
                + "اس باب کے تمام حصے، ان کا مواد، لغت کے تمام الفاظ اور تمام مشقیں (سوالات)\n"
                + "بھی حذف ہو جائیں گی۔\n\n"
                + "(Delete this chapter? All its components, their content, its glossary entries\n"
                + "and all its exercise questions will also be deleted.)",
                "حذف کی تصدیق — Confirm Delete",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        try {
            boolean deleted = facade.deleteChapter(selected.getId(), answer == JOptionPane.YES_OPTION);
            if (deleted) {   // the list refreshes itself (observer)
                showSuccess("باب حذف ہو گیا — Chapter deleted.");
            } else {
                showInfo("حذف منسوخ — Delete cancelled. Nothing was changed.");
            }
        } catch (BusinessException e) {
            showError(e.getMessage());
        }
    }

    /** @return the typed title, or null if the administrator pressed Cancel */
    private String askTitle(String dialogTitle, String startText) {
        JTextField field = new JTextField(startText, 28);
        field.setFont(UiStyle.TEXT_FONT);
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(new JLabel("باب کا عنوان — Chapter title:"), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(this, panel, dialogTitle,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result == JOptionPane.OK_OPTION ? field.getText() : null;
    }

    private ChapterDTO findInList(String chapterId) {
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getId().equals(chapterId)) {
                return listModel.get(i);
            }
        }
        return null;
    }

    private JButton button(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(UiStyle.SMALL_FONT);
        button.addActionListener(action);
        return button;
    }

    private void showSuccess(String message) {
        statusLabel.setForeground(UiStyle.SUCCESS_COLOR);
        statusLabel.setText(message);
    }

    private void showInfo(String message) {
        statusLabel.setForeground(UiStyle.MUTED_TEXT);
        statusLabel.setText(message);
    }

    private void showError(String message) {
        statusLabel.setForeground(UiStyle.ERROR_COLOR);
        statusLabel.setText(message.split("\n")[0]);
        JOptionPane.showMessageDialog(this, message, "خرابی — Error", JOptionPane.ERROR_MESSAGE);
    }
}
