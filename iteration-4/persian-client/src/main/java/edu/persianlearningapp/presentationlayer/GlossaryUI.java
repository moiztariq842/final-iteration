package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dto.Versioned;
import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Screen for UC-04: Manage chapter glossary (Persian word -> Urdu meaning).
 */
public class GlossaryUI extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int ID_COLUMN = 0;

    private final IBusinessFacade facade;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[] {"ID", "فارسی لفظ — Persian Word", "اردو معنی — Urdu Meaning"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel chapterLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");

    private String chapterId;
    private final Map<String, Integer> versions = new HashMap<String, Integer>();   // Iteration 4: entry id -> version

    public GlossaryUI(IBusinessFacade facade) {
        this.facade = facade;
        buildLayout();
        loadChapter(null);
    }

    /** Shows the glossary of a chapter (null clears the screen). */
    public void loadChapter(String newChapterId) {
        this.chapterId = newChapterId;
        tableModel.setRowCount(0);
        versions.clear();
        if (newChapterId == null) {
            chapterLabel.setText("کوئی باب منتخب نہیں — No chapter selected");
            return;
        }
        try {
            chapterLabel.setText("باب — Chapter: " + facade.getChapter(newChapterId).getTitle());
            List<GlossaryEntryDTO> entries = facade.getGlossaryEntries(newChapterId);
            for (GlossaryEntryDTO entry : entries) {
                tableModel.addRow(new Object[] {entry.getId(), entry.getPersianWord(), entry.getUrduMeaning()});
                versions.put(entry.getId(), entry.getVersion());
            }
            setStatus("کل الفاظ: " + entries.size() + "  |  Total entries: " + entries.size(), UiStyle.MUTED_TEXT);
        } catch (BusinessException e) {
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
        }
    }

    private void buildLayout() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("لغت کا انتظام — Glossary Management — UC-04");
        title.setFont(UiStyle.TITLE_FONT);
        chapterLabel.setFont(UiStyle.SMALL_FONT);
        JPanel north = new JPanel(new GridLayout(2, 1));
        north.add(title);
        north.add(chapterLabel);
        add(north, BorderLayout.NORTH);

        table.setFont(UiStyle.TEXT_FONT);
        table.setRowHeight(30);
        table.getTableHeader().setFont(UiStyle.SMALL_FONT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(ID_COLUMN).setMinWidth(0);   // id is kept but hidden
        table.getColumnModel().getColumn(ID_COLUMN).setMaxWidth(0);
        DefaultTableCellRenderer rightToLeft = new DefaultTableCellRenderer();
        rightToLeft.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(1).setCellRenderer(rightToLeft);
        table.getColumnModel().getColumn(2).setCellRenderer(rightToLeft);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttons.add(button("شامل کریں — Add", e -> addEntry()));
        buttons.add(button("ترمیم — Edit", e -> editEntry()));
        buttons.add(button("حذف — Delete", e -> deleteEntry()));
        buttons.add(button("تازہ کریں — Refresh", e -> loadChapter(chapterId)));
        statusLabel.setFont(UiStyle.SMALL_FONT);
        JPanel south = new JPanel(new BorderLayout());
        south.add(buttons, BorderLayout.NORTH);
        south.add(statusLabel, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
    }

    private void addEntry() {
        if (chapterId == null) {
            showError("براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
            return;
        }
        String[] typed = {"", ""};
        while (true) {
            typed = askWords("نیا لفظ — New Glossary Entry", typed[0], typed[1]);
            if (typed == null) {
                return;
            }
            try {
                facade.addGlossaryEntry(chapterId, typed[0], typed[1]);
                loadChapter(chapterId);
                setStatus("لفظ شامل ہو گیا — Entry added.", UiStyle.SUCCESS_COLOR);
                return;
            } catch (BusinessException e) {
                showError(e.getMessage()); // reopen the dialog with what was typed (BR-07)
            }
        }
    }

    private void editEntry() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("براہ کرم ترمیم کے لیے ایک لفظ منتخب کریں۔ (Please select an entry to edit.)");
            return;
        }
        String entryId = (String) tableModel.getValueAt(row, ID_COLUMN);
        String[] typed = {(String) tableModel.getValueAt(row, 1), (String) tableModel.getValueAt(row, 2)};
        while (true) {
            typed = askWords("لفظ میں ترمیم — Edit Glossary Entry", typed[0], typed[1]);
            if (typed == null) {
                return;
            }
            try {
                Integer version = versions.get(entryId);                    // Iteration 4: optimistic locking
                facade.updateGlossaryEntry(entryId, typed[0], typed[1],
                        version == null ? Versioned.ANY_VERSION : version);
                loadChapter(chapterId);
                setStatus("لفظ اپ ڈیٹ ہو گیا — Entry updated.", UiStyle.SUCCESS_COLOR);
                return;
            } catch (BusinessException e) {
                showError(e.getMessage());
                if (e.getKind() == BusinessException.Kind.CONFLICT) {
                    loadChapter(chapterId);                                  // show the other client's version
                    return;
                }
            }
        }
    }

    private void deleteEntry() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("براہ کرم حذف کے لیے ایک لفظ منتخب کریں۔ (Please select an entry to delete.)");
            return;
        }
        String entryId = (String) tableModel.getValueAt(row, ID_COLUMN);
        int answer = JOptionPane.showConfirmDialog(this,
                "کیا آپ واقعی یہ لفظ حذف کرنا چاہتے ہیں؟\n(Delete this glossary entry?)\n\n"
                + tableModel.getValueAt(row, 1) + "  =  " + tableModel.getValueAt(row, 2),
                "حذف کی تصدیق — Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        try {
            if (facade.deleteGlossaryEntry(entryId, answer == JOptionPane.YES_OPTION)) {
                loadChapter(chapterId);
                setStatus("لفظ حذف ہو گیا — Entry deleted.", UiStyle.SUCCESS_COLOR);
            } else {
                setStatus("حذف منسوخ — Delete cancelled.", UiStyle.INFO_COLOR);
            }
        } catch (BusinessException e) {
            showError(e.getMessage());
        }
    }

    /** @return {persianWord, urduMeaning}, or null if cancelled */
    private String[] askWords(String dialogTitle, String persian, String urdu) {
        JTextField persianField = rtlField(persian);
        JTextField urduField = rtlField(urdu);
        JPanel panel = new JPanel(new GridLayout(4, 1, 5, 5));
        panel.add(new JLabel("فارسی لفظ — Persian word:"));
        panel.add(persianField);
        panel.add(new JLabel("اردو معنی — Urdu meaning:"));
        panel.add(urduField);
        int result = JOptionPane.showConfirmDialog(this, panel, dialogTitle,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return null;
        }
        return new String[] {persianField.getText(), urduField.getText()};
    }

    private JTextField rtlField(String text) {
        JTextField field = new JTextField(text, 25);
        field.setFont(UiStyle.TEXT_FONT);
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return field;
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

    private void showError(String message) {
        setStatus(message, UiStyle.ERROR_COLOR);
        JOptionPane.showMessageDialog(this, message, "خرابی — Error", JOptionPane.ERROR_MESSAGE);
    }
}
