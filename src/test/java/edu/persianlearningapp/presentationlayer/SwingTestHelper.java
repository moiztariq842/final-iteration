package edu.persianlearningapp.presentationlayer;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

/**
 * Test helper for the screen tests (presentation layer). It finds the parts of a screen
 * (tick box, buttons, list, labels) the same way a user sees them - no window is opened,
 * and no dialog is shown, so the tests run without anyone clicking.
 */
final class SwingTestHelper {

    private SwingTestHelper() {
    }

    static <T> List<T> findAll(Container root, Class<T> type) {
        List<T> found = new ArrayList<T>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container) {
                found.addAll(findAll((Container) child, type));
            }
        }
        return found;
    }

    /** The "use this exercise type in this chapter" tick box. */
    static JCheckBox useTypeBox(Container screen) {
        return findAll(screen, JCheckBox.class).get(0);
    }

    /** The button whose text contains the given (English) word, e.g. "Add". */
    static JButton button(Container screen, String text) {
        for (JButton button : findAll(screen, JButton.class)) {
            if (button.getText().contains(text)) {
                return button;
            }
        }
        throw new AssertionError("No button with text " + text);
    }

    static boolean questionButtonsEnabled(Container screen) {
        for (String text : new String[] {"Add", "View / Edit", "Delete", "Up", "Down"}) {
            AbstractButton button = button(screen, text);
            if (!button.isEnabled()) {
                return false;
            }
        }
        return true;
    }

    static boolean questionButtonsDisabled(Container screen) {
        for (String text : new String[] {"Add", "View / Edit", "Delete", "Up", "Down"}) {
            if (button(screen, text).isEnabled()) {
                return false;
            }
        }
        return true;
    }

    /** The items currently shown in the question list. */
    static List<Object> listItems(Container screen) {
        JList<?> list = findAll(screen, JList.class).get(0);
        List<Object> items = new ArrayList<Object>();
        for (int i = 0; i < list.getModel().getSize(); i++) {
            items.add(list.getModel().getElementAt(i));
        }
        return items;
    }

    /** All label texts of the screen joined together (title, chapter line, status line). */
    static String labelText(Container screen) {
        StringBuilder text = new StringBuilder();
        for (JLabel label : findAll(screen, JLabel.class)) {
            text.append(label.getText()).append('\n');
        }
        return text.toString();
    }
}
