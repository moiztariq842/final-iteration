package edu.persianlearningapp.client;

import javax.swing.JComponent;
import javax.swing.RootPaneContainer;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;

/**
 * Iteration 4 (WP-03): while a remote call runs, a see-through layer over the active window eats mouse clicks
 * and shows a wait cursor; if the call takes longer than a moment it also says "Contacting the server...".
 * The window still repaints - nothing freezes.
 */
final class BusyOverlay extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int TEXT_DELAY_MILLIS = 400;

    private final transient RootPaneContainer window;
    private final Component previousGlassPane;
    private final boolean previousVisible;
    private final Timer textTimer;
    private boolean showText;

    private BusyOverlay(RootPaneContainer window) {
        this.window = window;
        this.previousGlassPane = window.getGlassPane();
        this.previousVisible = previousGlassPane.isVisible();
        setOpaque(false);
        addMouseListener(new MouseAdapter() { });                     // a listener makes the layer catch clicks
        addMouseMotionListener(new MouseAdapter() { });
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        textTimer = new Timer(TEXT_DELAY_MILLIS, e -> {
            showText = true;
            repaint();
        });
        textTimer.setRepeats(false);
    }

    /**
     * Covers the active window (if it is a Swing window that is not covered yet).
     * @return what to run to uncover it again (does nothing when nothing was covered)
     */
    static Runnable cover() {
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (!(active instanceof RootPaneContainer)
                || ((RootPaneContainer) active).getGlassPane() instanceof BusyOverlay) {   // a call inside a call
            return () -> { };
        }
        RootPaneContainer container = (RootPaneContainer) active;
        BusyOverlay overlay = new BusyOverlay(container);
        container.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.requestFocusInWindow();
        overlay.textTimer.start();
        return overlay::uncover;
    }

    private void uncover() {
        textTimer.stop();
        setVisible(false);
        window.setGlassPane(previousGlassPane);
        previousGlassPane.setVisible(previousVisible);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!showText) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setComposite(AlphaComposite.SrcOver);
        String text = "سرور سے رابطہ جاری ہے…  —  Contacting the server…";
        g2.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        FontMetrics metrics = g2.getFontMetrics();
        int width = metrics.stringWidth(text) + 40;
        int x = (getWidth() - width) / 2;
        int y = getHeight() / 2 - 24;
        g2.setColor(new Color(30, 41, 59));
        g2.fillRoundRect(x, y, width, 48, 14, 14);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x + 20, y + 30);
        g2.dispose();
    }
}
