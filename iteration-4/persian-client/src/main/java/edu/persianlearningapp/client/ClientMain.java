package edu.persianlearningapp.client;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dto.ServerStatusDTO;
import edu.persianlearningapp.presentationlayer.ConnectionStatusBar;
import edu.persianlearningapp.presentationlayer.MainFrame;
import edu.persianlearningapp.presentationlayer.UiStyle;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-03, Haroon Noor): COMPOSITION ROOT OF THE CLIENT (client.jar) - it replaces the Iteration 3
 * App. "The composition root changes; the screens do not": MainFrame and every screen still receive an
 * IBusinessFacade, but now it is
 *
 *   BackgroundCallProxy (SwingWorker threading + Retry/Reconnect)
 *     -> PersianLearningFacadeRmiClient (adapter: IBusinessFacade -> remote contract)
 *       -> RMI stub (proxy made by Java) -> network -> server laptop
 *
 * The client has no database, no DAO and no business object: only contract.jar and its own screens.
 */
public final class ClientMain {

    private static final Logger LOG = Logger.getLogger(ClientMain.class.getName());

    private ClientMain() {
    }

    public static void main(String[] args) {
        final ClientConfig config;
        try {
            config = ClientConfig.load();
        } catch (IllegalArgumentException e) {
            showStartupError("client.properties is not valid: " + e.getMessage());
            return;
        }
        // RMI time limits, so a dead server gives an error instead of a window that waits for ever
        System.setProperty("sun.rmi.transport.tcp.responseTimeout", String.valueOf(config.getTimeoutMillis()));
        System.setProperty("sun.rmi.transport.proxy.connectTimeout", String.valueOf(config.getTimeoutMillis()));

        // a transport failure already shown to the user only stops the screen's action - no second message
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            if (error instanceof RemoteAccessException && ((RemoteAccessException) error).isReported()) {
                LOG.fine("Action stopped after a reported transport failure: " + error.getMessage());
            } else {
                LOG.log(Level.SEVERE, "Unexpected error on " + thread.getName(), error);
            }
        });
        SwingUtilities.invokeLater(() -> start(config));
    }

    private static void start(ClientConfig config) {
        UiStyle.installTheme();

        RmiConnector connector = new RmiConnector(config);
        ServerStatusDTO status;
        try {
            status = BackgroundCallProxy.inBackground(connector::connect);   // lookup + version handshake
        } catch (RemoteAccessException e) {
            showStartupError("سرور سے رابطہ نہیں ہو سکا۔\n(Could not reach the server at " + connector.describe()
                    + ".)\n\nCheck that the server is running, that client.properties has its IP address,\n"
                    + "and that its firewall allows ports 1099 and 1100.\n\n" + e.getMessage());
            return;
        } catch (BusinessException e) {
            showStartupError(e.getMessage());                               // e.g. contract version mismatch
            return;
        } catch (Exception e) {
            showStartupError(String.valueOf(e));
            return;
        }

        PersianLearningFacadeRmiClient adapter = new PersianLearningFacadeRmiClient(connector, new EdtLearningEventSource());
        IBusinessFacade facade = BackgroundCallProxy.wrap(IBusinessFacade.class, adapter, adapter,
                new TransportFailureDialog());

        MainFrame frame = new MainFrame(facade);
        ConnectionStatusBar statusBar = new ConnectionStatusBar(adapter, frame::refreshAll, config.getPollSeconds());
        facade.addObserver(statusBar);                                      // own changes are not "stale"
        frame.setStatusBar(statusBar);
        statusBar.start(status);
        frame.setVisible(true);
    }

    private static void showStartupError(String message) {
        JOptionPane.showMessageDialog(null, message, "سرور — Server", JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }
}
