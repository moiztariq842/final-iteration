package edu.persianlearningapp.client;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.dto.ServerStatusDTO;

/**
 * Iteration 4 (WP-03): what the screens may know about the connection - without any java.rmi type.
 * Implemented by the RMI client adapter; used by the status bar and the "Reconnect / Retry" dialogs.
 */
public interface IServerConnection {

    /** Contract version and data revision of the server. @throws RemoteAccessException when unreachable */
    ServerStatusDTO getServerStatus();

    /** Looks the service up again in the registry and repeats the version handshake. */
    void reconnect() throws BusinessException;

    /** For the status bar, e.g. "192.168.1.20:1099/PersianLearningService". */
    String describeServer();
}
