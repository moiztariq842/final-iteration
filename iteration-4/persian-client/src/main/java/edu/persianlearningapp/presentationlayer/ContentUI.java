package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.businesslayer.LearningEvent;
import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.businesslayer.Observer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for UC-03: Manage chapter instructional content.
 * Left: the chapter's components in their configured order. Right: a right-to-left editor.
 * OBSERVER: reloads when the chapter's structure changes in the Structure tab, and updates the
 * "complete / incomplete" line whenever content changes.
 */
public class ContentUI extends JPanel implements Observer {

    private static final long serialVersionUID = 1L;

    private final IBusinessFacade facade;
    private final DefaultListModel<ChapterComponentDTO> listModel = new DefaultListModel<ChapterComponentDTO>();
    private final JList<ChapterComponentDTO> componentList = new JList<ChapterComponentDTO>(listModel);
    private final JTextArea editor = new JTextArea(14, 40);
    private final JLabel chapterLabel = new JLabel(" ");
    private final JLabel completenessLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");

    private String chapterId;

    public ContentUI(IBusinessFacade facade) {
        this.facade = facade;
        buildLayout();
        loadChapter(null);
    }

    /** OBSERVER: pull the event and react only to changes in the chapter shown here. */
    @Override
    public void update(LearningEventSource source) {
        LearningEvent event = source.getLastEvent();
        if (chapterId == null || !event.concernsChapter(chapterId)) {
            return;
        }
        if (event.getKind() == LearningEvent.Kind.STRUCTURE_CHANGED
                || event.getKind() == LearningEvent.Kind.CHAPTER_RENAMED) {
            loadChapter(chapterId);
        } else if (event.getKind() == LearningEvent.Kind.CONTENT_CHANGED) {
            try {
                updateCompleteness();
            } catch (BusinessException e) {
                setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
            }
        }
    }

    /** Shows the components of a chapter (null clears the screen). */
    public void loadChapter(String newChapterId) {
        this.chapterId = newChapterId;
        listModel.clear();
        editor.setText("");
        editor.setEnabled(false);
        if (newChapterId == null) {
            chapterLabel.setText("کوئی باب منتخب نہیں — No chapter selected");
            completenessLabel.setText(" ");
            return;
        }
        try {
            chapterLabel.setText("باب — Chapter: " + facade.getChapter(newChapterId).getTitle());
            List<ChapterComponentDTO> components = facade.getComponentsForEditing(newChapterId);
            for (ChapterComponentDTO component : components) {
                listModel.addElement(component);
            }
            if (components.isEmpty()) {
                setStatus("اس باب میں کوئی حصہ نہیں۔ پہلے ساخت ترتیب دیں۔"
                        + " — No components yet. Configure the structure first.", UiStyle.INFO_COLOR);
            } else {
                setStatus("ایک حصہ منتخب کریں — Select a component.", UiStyle.MUTED_TEXT);
            }
            updateCompleteness();
        } catch (BusinessException e) {
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
        }
    }

    private void buildLayout() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("مواد میں ترمیم — Manage Content — UC-03");
        title.setFont(UiStyle.TITLE_FONT);
        chapterLabel.setFont(UiStyle.SMALL_FONT);
        completenessLabel.setFont(UiStyle.SMALL_FONT);
        JPanel north = new JPanel(new GridLayout(3, 1));
        north.add(title);
        north.add(chapterLabel);
        north.add(completenessLabel);
        add(north, BorderLayout.NORTH);

        componentList.setFont(UiStyle.TEXT_FONT);
        componentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        componentList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        componentList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedContent();
            }
        });

        // right-to-left editor for Persian and Urdu (NFR-US-02)
        editor.setFont(UiStyle.TEXT_FONT);
        editor.setLineWrap(true);
        editor.setWrapStyleWord(true);
        editor.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(componentList), new JScrollPane(editor));
        split.setResizeWeight(0.3);
        add(split, BorderLayout.CENTER);

        JButton save = new JButton("محفوظ کریں — Save Content");
        save.setFont(UiStyle.SMALL_FONT);
        save.addActionListener(e -> saveContent());
        JButton remove = new JButton("مواد ہٹائیں — Remove Content");
        remove.setFont(UiStyle.SMALL_FONT);
        remove.addActionListener(e -> removeContent());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(remove);
        buttons.add(save);
        statusLabel.setFont(UiStyle.SMALL_FONT);
        JPanel south = new JPanel(new BorderLayout(8, 8));
        south.add(statusLabel, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
    }

    private void showSelectedContent() {
        ChapterComponentDTO selected = componentList.getSelectedValue();
        if (selected == null) {
            editor.setText("");
            editor.setEnabled(false);
            return;
        }
        try {
            editor.setText(facade.getComponentContent(selected.getId()));
            editor.setEnabled(true);
            editor.setCaretPosition(0);
            setStatus("ترمیم — Editing: " + selected.getType().getDisplayLabel(), UiStyle.MUTED_TEXT);
        } catch (BusinessException e) {
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
        }
    }

    private void saveContent() {
        ChapterComponentDTO selected = componentList.getSelectedValue();
        if (selected == null) {
            setStatus("پہلے ایک حصہ منتخب کریں — Select a component first.", UiStyle.ERROR_COLOR);
            return;
        }
        try {
            facade.saveComponentContent(selected.getId(), editor.getText());
            setStatus("مواد محفوظ ہو گیا — Content saved.", UiStyle.SUCCESS_COLOR);
            // the completeness line was already updated by update() - this screen observes the facade
        } catch (BusinessException e) {
            // the typed text stays in the editor so nothing is lost (BR-07)
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
            JOptionPane.showMessageDialog(this, e.getMessage(), "خرابی — Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeContent() {
        ChapterComponentDTO selected = componentList.getSelectedValue();
        if (selected == null) {
            setStatus("پہلے ایک حصہ منتخب کریں — Select a component first.", UiStyle.ERROR_COLOR);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "کیا آپ اس حصے کا مواد ہٹانا چاہتے ہیں؟\n(Remove the content of this component?)",
                "تصدیق — Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            facade.removeComponentContent(selected.getId());
            editor.setText("");
            setStatus("مواد ہٹا دیا گیا — Content removed.", UiStyle.SUCCESS_COLOR);
        } catch (BusinessException e) {
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
        }
    }

    /** BR-02: shows whether every component of the chapter has content. */
    private void updateCompleteness() throws BusinessException {
        if (chapterId == null) {
            return;
        }
        if (facade.isChapterComplete(chapterId)) {
            completenessLabel.setForeground(UiStyle.SUCCESS_COLOR);
            completenessLabel.setText("باب مکمل ہے — Chapter is complete.");
            return;
        }
        List<String> missing = new ArrayList<String>();
        for (ChapterComponentDTO component : facade.getIncompleteComponents(chapterId)) {
            missing.add(component.getType().getEnglishLabel());
        }
        completenessLabel.setForeground(UiStyle.INFO_COLOR);
        completenessLabel.setText(missing.isEmpty()
                ? "باب نامکمل ہے — Chapter is incomplete (no components)."
                : "مواد باقی ہے — Content missing in: " + String.join(", ", missing));
    }

    private void setStatus(String message, Color color) {
        statusLabel.setText(message.split("\n")[0]);
        statusLabel.setForeground(color);
    }
}
