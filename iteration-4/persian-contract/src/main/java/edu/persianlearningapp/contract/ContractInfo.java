package edu.persianlearningapp.contract;

/**
 * Iteration 4 (WP-01, Moiz Tariq): facts about the shared contract that client and server must agree on.
 *
 * The client sends its VERSION when it connects; the server logs it and refuses a different one, so an
 * old client.jar never talks to a newer server.jar with changed DTOs (that would otherwise fail later
 * with InvalidClassException). The defaults below are used when a properties file gives no value.
 */
public final class ContractInfo {

    /** Change this whenever a remote method or a DTO changes, and rebuild all three JARs. */
    public static final String VERSION = "4.0";

    /** The name the server binds in the RMI registry and the client looks up. */
    public static final String DEFAULT_SERVICE_NAME = "PersianLearningService";

    /** The RMI registry port (the "phone book"). */
    public static final int DEFAULT_REGISTRY_PORT = 1099;

    /** The fixed port the remote object is exported on, so a firewall rule can allow it. */
    public static final int DEFAULT_SERVICE_PORT = 1100;

    private ContractInfo() {
    }
}
