package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for UC-02: Configure chapter structure.
 * The administrator picks components, orders them and presses Save.
 * Ordering and saving rules are in StructureBO (reached through the IBusinessFacade).
 */
public class StructureUI extends JPanel {

    private static final long serialVersionUID = 1L;

    private final IBusinessFacade facade;
    private final DefaultListModel<ComponentType> availableModel = new DefaultListModel<ComponentType>();
    private final DefaultListModel<ComponentType> selectedModel = new DefaultListModel<ComponentType>();
    private final JList<ComponentType> availableList = new JList<ComponentType>(availableModel);
    private final JList<ComponentType> selectedList = new JList<ComponentType>(selectedModel);
    private final JLabel chapterLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");

    private String chapterId;
    private List<ComponentType> savedTypes = new ArrayList<ComponentType>();

    public StructureUI(IBusinessFacade facade) {
        this.facade = facade;
        buildLayout();
        loadChapter(null);
    }

    /** Shows the saved structure of a chapter (null clears the screen). */
    public void loadChapter(String newChapterId) {
        this.chapterId = newChapterId;
        savedTypes = new ArrayList<ComponentType>();
        if (newChapterId == null) {
            chapterLabel.setText("کوئی باب منتخب نہیں — No chapter selected");
            showSelection(savedTypes);
            return;
        }
        try {
            chapterLabel.setText("باب — Chapter: " + facade.getChapter(newChapterId).getTitle());
            for (ChapterComponentDTO component : facade.getChapterStructure(newChapterId)) {
                savedTypes.add(component.getType());
            }
            showSelection(savedTypes);
            setStatus(" ", UiStyle.MUTED_TEXT);
        } catch (BusinessException e) {
            this.chapterId = null;
            showSelection(new ArrayList<ComponentType>());
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
        }
    }

    private void buildLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel("باب کی ساخت — Configure Chapter Structure — UC-02");
        title.setFont(UiStyle.TITLE_FONT);
        chapterLabel.setFont(UiStyle.SMALL_FONT);
        JPanel north = new JPanel(new GridLayout(2, 1));
        north.add(title);
        north.add(chapterLabel);
        add(north, BorderLayout.NORTH);

        configureList(availableList, ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        configureList(selectedList, ListSelectionModel.SINGLE_SELECTION);

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 8));
        buttons.add(button("شامل کریں ← Add", e -> addSelected()));
        buttons.add(button("ہٹائیں → Remove", e -> removeSelected()));
        buttons.add(button("اوپر ↑ Up", e -> move(true)));
        buttons.add(button("نیچے ↓ Down", e -> move(false)));
        JPanel buttonColumn = new JPanel(new BorderLayout());
        buttonColumn.add(buttons, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(1, 3, 10, 0));
        center.add(titled("دستیاب حصے — Available", availableList));
        center.add(buttonColumn);
        center.add(titled("منتخب حصے (ترتیب سے) — Selected (in order)", selectedList));
        add(center, BorderLayout.CENTER);

        statusLabel.setFont(UiStyle.SMALL_FONT);
        JPanel south = new JPanel(new BorderLayout(10, 0));
        south.add(button("محفوظ کریں — Save Structure", e -> save()), BorderLayout.LINE_START);
        south.add(statusLabel, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    private void configureList(JList<ComponentType> list, int selectionMode) {
        list.setFont(UiStyle.TEXT_FONT);
        list.setSelectionMode(selectionMode);
        list.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        list.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> source, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(source, value, index, selected, focus);
                setText(((ComponentType) value).getDisplayLabel());
                return this;
            }
        });
    }

    private void addSelected() {
        List<ComponentType> chosen = availableList.getSelectedValuesList();
        if (chosen.isEmpty()) {
            setStatus("پہلے دستیاب حصوں میں سے حصہ چنیں — Choose an available component first.", UiStyle.INFO_COLOR);
            return;
        }
        List<ComponentType> updated = currentSelection();
        updated.addAll(chosen);
        showSelection(updated);
        setStatus("ابھی محفوظ نہیں — Not saved yet.", UiStyle.INFO_COLOR);
    }

    private void removeSelected() {
        ComponentType chosen = selectedList.getSelectedValue();
        if (chosen == null) {
            setStatus("پہلے منتخب حصوں میں سے حصہ چنیں — Choose a selected component first.", UiStyle.INFO_COLOR);
            return;
        }
        List<ComponentType> updated = currentSelection();
        updated.remove(chosen);
        showSelection(updated);
        setStatus("ابھی محفوظ نہیں — Not saved yet.", UiStyle.INFO_COLOR);
    }

    private void move(boolean up) {
        ComponentType chosen = selectedList.getSelectedValue();
        if (chosen == null) {
            setStatus("پہلے منتخب حصوں میں سے حصہ چنیں — Choose a selected component first.", UiStyle.INFO_COLOR);
            return;
        }
        List<ComponentType> current = currentSelection();
        List<ComponentType> moved = up
                ? facade.moveComponentUp(current, chosen)
                : facade.moveComponentDown(current, chosen);
        showSelection(moved);
        selectedList.setSelectedValue(chosen, true);
        setStatus("ابھی محفوظ نہیں — Not saved yet.", UiStyle.INFO_COLOR);
    }

    private void save() {
        if (chapterId == null) {
            setStatus("پہلے باب منتخب کریں — Select a chapter first.", UiStyle.ERROR_COLOR);
            return;
        }
        List<ComponentType> selection = currentSelection();

        // removing a component also deletes its content, so ask first
        List<String> removed = new ArrayList<String>();
        for (ComponentType type : savedTypes) {
            if (!selection.contains(type)) {
                removed.add(type.getDisplayLabel());
            }
        }
        if (!removed.isEmpty()) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "یہ حصے ہٹا دیے جائیں گے اور ان کا مواد بھی حذف ہو جائے گا:\n"
                    + "These components and their content will be deleted:\n\n" + String.join("\n", removed),
                    "تصدیق — Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                setStatus("محفوظ نہیں کیا گیا — Save cancelled.", UiStyle.INFO_COLOR);
                return;
            }
        }

        try {
            facade.saveChapterStructure(chapterId, selection);
            savedTypes = selection;
            setStatus("ساخت محفوظ ہو گئی — Structure saved.", UiStyle.SUCCESS_COLOR);
        } catch (BusinessException e) {
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
            JOptionPane.showMessageDialog(this, e.getMessage(), "خرابی — Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private List<ComponentType> currentSelection() {
        List<ComponentType> list = new ArrayList<ComponentType>();
        for (int i = 0; i < selectedModel.size(); i++) {
            list.add(selectedModel.get(i));
        }
        return list;
    }

    private void showSelection(List<ComponentType> selected) {
        selectedModel.clear();
        availableModel.clear();
        for (ComponentType type : selected) {
            selectedModel.addElement(type);
        }
        for (ComponentType type : facade.getSupportedComponents()) {
            if (!selected.contains(type)) {
                availableModel.addElement(type);
            }
        }
    }

    private JPanel titled(String heading, JList<ComponentType> list) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        JLabel label = new JLabel(heading);
        label.setFont(UiStyle.SMALL_FONT);
        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        return panel;
    }

    private JButton button(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(UiStyle.SMALL_FONT);
        button.addActionListener(action);
        return button;
    }

    private void setStatus(String message, Color color) {
        statusLabel.setText(message.split("\n")[0]);
        statusLabel.setForeground(color);
    }
}
