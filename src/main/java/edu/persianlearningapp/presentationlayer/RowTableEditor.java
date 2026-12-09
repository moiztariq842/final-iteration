package edu.persianlearningapp.presentationlayer;

import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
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
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reusable table for editing an ordered list of rows inside a question editor:
 * answer options (UC-05), matching pairs (UC-06) and accepted alternatives (UC-07, UC-08).
 *
 * Buttons: Add, Remove (asks for confirmation, BR-11), Up and Down (re-order).
 * Each row also keeps a hidden id (the last column) so an edited option or pair keeps
 * its identity. Text columns are right-to-left for Persian and Urdu (NFR-US-02).
 */
class RowTableEditor extends JPanel {

    private static final long serialVersionUID = 1L;

    private final DefaultTableModel model;
    private final JTable table;
    private final String itemName;
    private final Class<?>[] columnClasses;
    private final int idColumn;
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));

    /**
     * @param columnNames   visible column titles
     * @param columnClasses String.class for text, Boolean.class for a tick box
     * @param itemName      what one row is, used in messages, e.g. "آپشن (option)"
     */
    RowTableEditor(String[] columnNames, Class<?>[] columnClasses, String itemName) {
        super(new BorderLayout(5, 5));
        this.itemName = itemName;
        this.columnClasses = columnClasses.clone();
        this.idColumn = columnNames.length;

        String[] allColumns = Arrays.copyOf(columnNames, columnNames.length + 1);
        allColumns[idColumn] = "ID";
        model = new DefaultTableModel(allColumns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public Class<?> getColumnClass(int column) {
                return column < RowTableEditor.this.columnClasses.length
                        ? RowTableEditor.this.columnClasses[column] : String.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column != idColumn;
            }
        };

        table = new JTable(model);
        table.setFont(UiStyle.TEXT_FONT);
        table.setRowHeight(30);
        table.getTableHeader().setFont(UiStyle.SMALL_FONT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);

        DefaultTableCellRenderer rightToLeft = new DefaultTableCellRenderer();
        rightToLeft.setHorizontalAlignment(SwingConstants.RIGHT);
        JTextField rtlEditorField = new JTextField();
        rtlEditorField.setFont(UiStyle.TEXT_FONT);
        rtlEditorField.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        for (int c = 0; c < columnClasses.length; c++) {
            if (columnClasses[c] == String.class) {
                table.getColumnModel().getColumn(c).setCellRenderer(rightToLeft);
                table.getColumnModel().getColumn(c).setCellEditor(new DefaultCellEditor(rtlEditorField));
            } else {
                table.getColumnModel().getColumn(c).setMaxWidth(110);
            }
        }
        table.removeColumn(table.getColumnModel().getColumn(idColumn)); // hidden, but kept in the model
        table.setPreferredScrollableViewportSize(new Dimension(560, 160));

        buttons.add(button("شامل کریں — Add", e -> addEmptyRow()));
        buttons.add(button("ہٹائیں — Remove", e -> removeSelectedRow()));
        buttons.add(button("اوپر ↑ Up", e -> moveSelectedRow(true)));
        buttons.add(button("نیچے ↓ Down", e -> moveSelectedRow(false)));

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    /** Lets a screen add its own button, e.g. "Add from glossary". */
    void addButton(JButton extraButton) {
        buttons.add(extraButton);
    }

    /** Adds a row for a new item (no id yet). */
    void addRow(Object... values) {
        addRowWithId(null, values);
    }

    /** Adds a row for an existing item, keeping its id. */
    void addRowWithId(String id, Object... values) {
        Object[] row = new Object[idColumn + 1];
        for (int c = 0; c < idColumn; c++) {
            row[c] = c < values.length ? values[c] : emptyValue(c);
        }
        row[idColumn] = id;
        model.addRow(row);
    }

    /** All rows in their current order; each array ends with the hidden id (may be null). */
    List<Object[]> getRows() {
        stopEditing();
        List<Object[]> rows = new ArrayList<Object[]>();
        for (int r = 0; r < model.getRowCount(); r++) {
            Object[] row = new Object[idColumn + 1];
            for (int c = 0; c <= idColumn; c++) {
                row[c] = model.getValueAt(r, c);
            }
            rows.add(row);
        }
        return rows;
    }

    /** Values of the first column as text, in order (for single-column lists of answers). */
    List<String> getFirstColumnTexts() {
        List<String> texts = new ArrayList<String>();
        for (Object[] row : getRows()) {
            texts.add(row[0] == null ? "" : row[0].toString());
        }
        return texts;
    }

    private void addEmptyRow() {
        stopEditing();
        addRow();
        int last = model.getRowCount() - 1;
        table.setRowSelectionInterval(last, last);
        int firstTextColumn = firstTextColumn();
        if (firstTextColumn >= 0) {
            table.editCellAt(last, firstTextColumn);
            if (table.getEditorComponent() != null) {
                table.getEditorComponent().requestFocusInWindow();
            }
        }
    }

    /** BR-11: removing an option, pair or alternative asks for confirmation first. */
    private void removeSelectedRow() {
        stopEditing();
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "پہلے ایک " + itemName + " منتخب کریں۔\n(Select a row first.)",
                    "توجہ — Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "کیا آپ یہ " + itemName + " ہٹانا چاہتے ہیں؟\n(Remove this item? It is removed when you save.)",
                "تصدیق — Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            model.removeRow(row);
        }
    }

    private void moveSelectedRow(boolean up) {
        stopEditing();
        int row = table.getSelectedRow();
        int target = up ? row - 1 : row + 1;
        if (row < 0 || target < 0 || target >= model.getRowCount()) {
            return;
        }
        model.moveRow(row, row, target);
        table.setRowSelectionInterval(target, target);
    }

    private void stopEditing() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private Object emptyValue(int column) {
        return columnClasses[column] == Boolean.class ? Boolean.FALSE : "";
    }

    private int firstTextColumn() {
        for (int c = 0; c < columnClasses.length; c++) {
            if (columnClasses[c] == String.class) {
                return c;
            }
        }
        return -1;
    }

    private static JButton button(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(UiStyle.SMALL_FONT);
        button.addActionListener(action);
        return button;
    }
}
