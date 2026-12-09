package edu.persianlearningapp.presentationlayer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * The application's ONE visual theme: fonts, colours and the few building blocks every screen
 * uses (buttons, cards, headers, badges), so all screens look and behave the same (consistency).
 *
 * Tahoma, installed on every Windows computer, displays every Persian and Urdu character clearly,
 * also at small sizes (NFR-US-04); the whole application uses this one font family. Colours were
 * chosen for strong text contrast; status is never shown by colour alone but always with words
 * too (accessibility). Persian/Urdu reading text is right-to-left (NFR-US-02).
 */
public final class UiStyle {

    // ---------- fonts ----------
    /** The ONE font family of the application; change it here and every screen follows. */
    static final String FONT_FAMILY = "Tahoma";
    static final Font TITLE_FONT = new Font(FONT_FAMILY, Font.BOLD, 20);
    static final Font TEXT_FONT = new Font(FONT_FAMILY, Font.PLAIN, 17);
    static final Font SMALL_FONT = new Font(FONT_FAMILY, Font.PLAIN, 15);
    static final Font HEADING_FONT = new Font(FONT_FAMILY, Font.BOLD, 26);
    static final Font SUBHEADING_FONT = new Font(FONT_FAMILY, Font.BOLD, 18);
    static final Font READING_FONT = new Font(FONT_FAMILY, Font.PLAIN, 22);
    static final Font SCORE_FONT = new Font(FONT_FAMILY, Font.BOLD, 56);

    // ---------- DARK THEME: status colours, bright enough to read on a dark background ----------
    static final Color SUCCESS_COLOR = new Color(74, 222, 128);
    static final Color ERROR_COLOR = new Color(248, 113, 113);
    static final Color INFO_COLOR = new Color(251, 191, 36);

    // ---------- DARK THEME: surfaces, text and the blue accent ----------
    static final Color BACKGROUND = new Color(17, 24, 39);          // page background
    static final Color SURFACE = new Color(31, 41, 55);             // cards, lists, text boxes
    static final Color SURFACE_HOVER = new Color(44, 56, 74);
    static final Color TOP_BAR = new Color(11, 18, 32);
    static final Color BORDER = new Color(55, 65, 81);
    static final Color TEXT = new Color(229, 231, 235);
    static final Color MUTED_TEXT = new Color(156, 163, 175);
    static final Color PRIMARY = new Color(37, 99, 235);            // blue accent, white text on it
    static final Color PRIMARY_DARK = new Color(29, 78, 216);       // pressed / hover
    static final Color PRIMARY_LIGHT = new Color(30, 58, 138);      // blue tint behind badges and highlights
    static final Color ACCENT_TEXT = new Color(147, 197, 253);      // blue text on dark surfaces
    static final Color HEADER_SUBTITLE = new Color(219, 234, 254);
    static final Color SUCCESS_LIGHT = new Color(20, 83, 45);
    static final Color ERROR_LIGHT = new Color(127, 29, 29);
    static final Color WARNING_LIGHT = new Color(120, 53, 15);
    static final Color INFO_LIGHT = new Color(49, 46, 129);
    static final Color INFO_DARK = new Color(165, 180, 252);        // similarity information text

    static final int GAP = 12;

    private UiStyle() {
    }

    /**
     * Installs the dark theme for EVERY screen and dialog (administrator and learner alike), using
     * Java's built-in Nimbus look and feel with the colours above - no extra library is needed.
     * Called once in App before the first window is created.
     */
    public static void installTheme() {   // Iteration 4: public, called by ClientMain
        UIManager.put("control", BACKGROUND);
        UIManager.put("info", SURFACE);
        UIManager.put("nimbusBase", new Color(15, 23, 42));
        UIManager.put("nimbusBlueGrey", new Color(51, 65, 85));
        UIManager.put("nimbusLightBackground", SURFACE);
        UIManager.put("nimbusFocus", ACCENT_TEXT);
        UIManager.put("nimbusSelectionBackground", PRIMARY);
        UIManager.put("nimbusSelectedText", Color.WHITE);
        UIManager.put("nimbusInfoBlue", PRIMARY);
        UIManager.put("nimbusDisabledText", new Color(107, 114, 128));
        UIManager.put("nimbusAlertYellow", INFO_COLOR);
        UIManager.put("nimbusRed", ERROR_COLOR);
        UIManager.put("nimbusGreen", SUCCESS_COLOR);
        UIManager.put("nimbusOrange", PRIMARY);                     // Nimbus paints progress bars with it
        UIManager.put("text", TEXT);
        UIManager.put("defaultFont", SMALL_FONT);
        UIManager.put("TitledBorder.titleColor", TEXT);
        UIManager.put("TitledBorder.font", SMALL_FONT.deriveFont(Font.BOLD));
        UIManager.put("Button.disabledText", MUTED_TEXT);
        UIManager.put("Table.alternateRowColor", new Color(36, 47, 63));
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // the default look and feel still works; only the colours are less consistent
        }
    }

    // ---------- buttons ----------

    /** The main action of a screen: filled with the primary colour. */
    static JButton primaryButton(String text) {
        return flatButton(text, PRIMARY, Color.WHITE, PRIMARY_DARK);
    }

    /** Secondary actions: dark surface, blue text and a thin border. */
    static JButton secondaryButton(String text) {
        JButton button = flatButton(text, SURFACE, ACCENT_TEXT, SURFACE_HOVER);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(9, 18, 9, 18)));
        return button;
    }

    private static JButton flatButton(String text, final Color background, Color foreground, final Color hover) {
        final JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(SMALL_FONT.deriveFont(Font.BOLD));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 19, 10, 19));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(background);
            }
        });
        return button;
    }

    // ---------- containers and text ----------

    /** A card on the page: a slightly lighter dark surface with a thin border and inner padding. */
    static JPanel card() {
        JPanel card = new JPanel(new BorderLayout(GAP, GAP));
        card.setBackground(SURFACE);
        card.setBorder(cardBorder(18));
        return card;
    }

    static Border cardBorder(int padding) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(padding, padding, padding, padding));
    }

    /** The coloured title bar at the top of a learner screen: a title and one line of help. */
    static JPanel header(JLabel title, JLabel subtitle) {
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setBackground(PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        title.setFont(HEADING_FONT);
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.NORTH);
        if (subtitle != null) {
            subtitle.setFont(SMALL_FONT);
            subtitle.setForeground(HEADER_SUBTITLE);
            header.add(subtitle, BorderLayout.SOUTH);
        }
        return header;
    }

    static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** A small coloured tag with words, e.g. a status ("Correct") or a question type. */
    static JLabel badge(String text, Color foreground, Color background) {
        JLabel badge = new JLabel(text, SwingConstants.CENTER);
        badge.setFont(SMALL_FONT.deriveFont(Font.BOLD, 14f));
        badge.setForeground(foreground);
        badge.setBackground(background);
        badge.setOpaque(true);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return badge;
    }

    /** Read-only, wrapping, right-to-left text for Persian and Urdu reading content. */
    static JTextArea readingText(String text, Font font) {
        JTextArea area = new JTextArea(text == null ? "" : text);
        area.setFont(font);
        area.setForeground(TEXT);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBackground(new Color(0, 0, 0, 0));            // fully transparent: the card colour shows through
        area.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return area;
    }

    /** A transparent panel with the given layout, for grouping inside cards. */
    static JPanel clear(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static void setAccessibleName(JComponent component, String name) {
        component.getAccessibleContext().setAccessibleName(name);
    }
}
