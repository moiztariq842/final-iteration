package edu.persianlearningapp.server;

import edu.persianlearningapp.contract.ContractInfo;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Iteration 4 (WP-02, Wabil Rehman): the server's network settings, from server.properties.
 * A Java system property with the same name overrides the file, e.g. -Drmi.hostname=192.168.1.20
 *
 *   rmi.hostname     the address clients use to reach this machine (its LAN IP for a two-laptop run);
 *                    empty = localhost (one-machine run)
 *   rmi.registryPort the RMI registry port (default 1099)
 *   rmi.servicePort  the fixed port of the exported service (default 1100) - open both in the firewall
 *   rmi.serviceName  the name bound in the registry (default PersianLearningService)
 */
public final class ServerConfig {

    public static final String FILE = "server.properties";

    private final String hostname;
    private final int registryPort;
    private final int servicePort;
    private final String serviceName;

    public ServerConfig(String hostname, int registryPort, int servicePort, String serviceName) {
        this.hostname = hostname;
        this.registryPort = registryPort;
        this.servicePort = servicePort;
        this.serviceName = serviceName;
    }

    /** Reads server.properties (if present) and the -D overrides. */
    public static ServerConfig load() {
        Properties file = new Properties();
        try (InputStream in = new FileInputStream(FILE)) {
            file.load(in);
        } catch (IOException missing) {
            // no server.properties: the defaults are used
        }
        return new ServerConfig(
                setting(file, "rmi.hostname", "localhost"),
                port(setting(file, "rmi.registryPort", String.valueOf(ContractInfo.DEFAULT_REGISTRY_PORT))),
                port(setting(file, "rmi.servicePort", String.valueOf(ContractInfo.DEFAULT_SERVICE_PORT))),
                setting(file, "rmi.serviceName", ContractInfo.DEFAULT_SERVICE_NAME));
    }

    private static String setting(Properties file, String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            value = file.getProperty(key);
        }
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    private static int port(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("Port out of range: " + value);
            }
            return port;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a port number: " + value, e);
        }
    }

    public String getHostname() {
        return hostname;
    }

    public int getRegistryPort() {
        return registryPort;
    }

    public int getServicePort() {
        return servicePort;
    }

    public String getServiceName() {
        return serviceName;
    }

    @Override
    public String toString() {
        return "rmi://" + hostname + ":" + registryPort + "/" + serviceName + " (service port " + servicePort + ")";
    }
}
