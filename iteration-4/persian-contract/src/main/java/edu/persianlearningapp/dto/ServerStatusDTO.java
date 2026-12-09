package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * Iteration 4 (WP-01): what the server says about itself when a client connects, and on every status poll.
 *   - contractVersion : the version of the shared contract the server was built with (must match the client's);
 *   - dataRevision    : goes up by one after every successful change by ANY client. A client that loaded its
 *                       screens at revision 7 and now sees 9 knows its data may be stale.
 */
public class ServerStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String contractVersion;
    private final long dataRevision;
    private final long serverStartedAt;

    public ServerStatusDTO(String contractVersion, long dataRevision, long serverStartedAt) {
        this.contractVersion = contractVersion;
        this.dataRevision = dataRevision;
        this.serverStartedAt = serverStartedAt;
    }

    public String getContractVersion() {
        return contractVersion;
    }

    public long getDataRevision() {
        return dataRevision;
    }

    /** When the server process started (milliseconds since 1970); changes when the server restarts. */
    public long getServerStartedAt() {
        return serverStartedAt;
    }
}
