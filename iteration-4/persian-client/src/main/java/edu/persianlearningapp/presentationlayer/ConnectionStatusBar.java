package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.businesslayer.Observer;
import edu.persianlearningapp.client.IServerConnection;
import edu.persianlearningapp.contract.ContractInfo;
import edu.persianlearningapp.dto.ServerStatusDTO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.concurrent.ExecutionException;

/**
 * Iteration 4 (WP-03, Haroon Noor): the bar at the bottom of the client window - connection state and STALE DATA.
 *
 * Every few seconds it asks the server for its status on a SwingWorker thread (never on the EDT) and shows:
 *   - green  : connected, the screens show the latest data;
 *   - amber  : another client changed data since this window loaded it (the server's data revision moved, or
 *              the server restarted) - the data on screen MAY BE OUT OF DATE; "Refresh" reloads every screen;
 *   - red    : the server is not reachable - "Reconnect" looks it up again.
 * It also OBSERVES this client's own events: after our own successful change the screens refresh themselves,
 * so the new revision is accepted as seen (our own change is not "stale").
 */
public class ConnectionStatusBar extends JPanel implements Observer {

    private static final long serialVersionUID = 1L;
    private static final Color OK = new Color(74, 222, 128);
    private static final Color STALE = new Color(251, 191, 36);
    private static final Color DOWN = new Color(248, 113, 113);

    private final transient IServerConnection server;
    private final transient Runnable refreshAll;
    private final Timer timer;
    private final JLabel label = new JLabel(" ");
    private final JButton refreshButton = UiStyle.secondaryButton("تازہ کریں — Refresh");
    private final JButton reconnectButton = UiStyle.secondaryButton("دوبارہ جڑیں — Reconnect");

    private long seenRevision = -1;
    private long seenStart = -1;
    private boolean stale;
    private boolean polling;

    public ConnectionStatusBar(IServerConnection server, Runnable refreshAll, int pollSeconds) {
        super(new BorderLayout(12, 0));
        this.server = server;
        this.refreshAll = refreshAll;
        setBackground(UiStyle.TOP_BAR);
        setBorder(BorderFactory.createEmptyBorder(4, 18, 4, 18));
        label.setFont(UiStyle.SMALL_FONT);
        add(label, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        buttons.setOpaque(false);
        refreshButton.addActionListener(e -> refreshNow());
        reconnectButton.addActionListener(e -> reconnect());
        buttons.add(refreshButton);
        buttons.add(reconnectButton);
        add(buttons, BorderLayout.LINE_END);
        timer = new Timer(pollSeconds * 1000, e -> poll());
    }

    /** Starts polling; the status from the first connection counts as "seen". */
    public void start(ServerStatusDTO initial) {
        accept(initial);
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    /** OBSERVER: this client changed something and its screens refreshed - that revision is not stale. */
    @Override
    public void update(LearningEventSource source) {
        if (!stale) {
            fetch(true);
        }
    }

    // ---------------------------------------------------------------- actions

    void refreshNow() {
        refreshAll.run();                                   // every screen reloads from the server
        fetch(true);
    }

    private void reconnect() {
        reconnectButton.setEnabled(false);
        new SwingWorker<ServerStatusDTO, Void>() {
            @Override
            protected ServerStatusDTO doInBackground() throws Exception {
                server.reconnect();
                return server.getServerStatus();
            }

            @Override
            protected void done() {
                reconnectButton.setEnabled(true);
                try {
                    show(get(), false);
                } catch (InterruptedException | ExecutionException e) {
                    showDown(e.getCause() == null ? e : e.getCause());
                }
            }
        }.execute();
    }

    private void poll() {
        fetch(false);
    }

    /** Asks for the status in the background; markSeen = accept the current revision as loaded. */
    private void fetch(boolean markSeen) {
        if (polling) {
            return;
        }
        polling = true;
        new SwingWorker<ServerStatusDTO, Void>() {
            @Override
            protected ServerStatusDTO doInBackground() {
                return server.getServerStatus();
            }

            @Override
            protected void done() {
                polling = false;
                try {
                    show(get(), markSeen);
                } catch (InterruptedException | ExecutionException e) {
                    showDown(e.getCause() == null ? e : e.getCause());
                }
            }
        }.execute();
    }

    // ---------------------------------------------------------------- showing the state (on the EDT)

    void show(ServerStatusDTO status, boolean markSeen) {
        if (markSeen || seenRevision < 0) {
            accept(status);
            return;
        }
        if (status.getServerStartedAt() != seenStart || status.getDataRevision() != seenRevision) {
            stale = true;
            setState(STALE, "⚠ کسی اور صارف نے سرور پر ڈیٹا بدلا ہے — اسکرین پرانی ہو سکتی ہے۔  "
                    + "Another user changed data on the server - what you see may be out of date. Press Refresh.");
        } else if (!stale) {
            showConnected();
        }
    }

    private void accept(ServerStatusDTO status) {
        seenRevision = status.getDataRevision();
        seenStart = status.getServerStartedAt();
        stale = false;
        showConnected();
    }

    private void showConnected() {
        setState(OK, "● " + server.describeServer() + "  ·  contract " + ContractInfo.VERSION
                + "  ·  ڈیٹا تازہ ہے — data is up to date");
    }

    private void showDown(Throwable cause) {
        setState(DOWN, "✖ سرور دستیاب نہیں — Server not reachable (" + cause.getClass().getSimpleName()
                + "). Your screens keep their data; press Reconnect.");
    }

    private void setState(Color color, String text) {
        label.setForeground(color);
        label.setText(text);
        label.setToolTipText(text);
    }

    /** For tests. */
    boolean isStale() {
        return stale;
    }

    String getStatusText() {
        return label.getText();
    }
}
