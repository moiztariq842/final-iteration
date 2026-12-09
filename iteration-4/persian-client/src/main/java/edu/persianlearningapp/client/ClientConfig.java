package edu.persianlearningapp.client;

import edu.persianlearningapp.contract.ContractInfo;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Iteration 4 (WP-03, Haroon Noor): where the server is, from client.properties.
 * A Java system property with the same name overrides the file, e.g. -Dserver.host=192.168.1.20
 *
 *   server.host          the server laptop's IP address or name (default localhost)
 *   server.registryPort  the server's RMI registry port (default 1099)
 *   server.serviceName   the name the server bound (default PersianLearningService)
 *   server.pollSeconds   how often the status bar asks whether data changed (default 5)
 *   server.timeoutMillis how long to wait for a connection or a reply before giving up (default 10000)
 */
public final class ClientConfig {

    public static final String FILE = "client.properties";

    private final String host;
    private final int registryPort;
    private final String serviceName;
    private final int pollSeconds;
    private final int timeoutMillis;

    public ClientConfig(String host, int registryPort, String serviceName, int pollSeconds, int timeoutMillis) {
        this.host = host;
        this.registryPort = registryPort;
        this.serviceName = serviceName;
        this.pollSeconds = pollSeconds;
        this.timeoutMillis = timeoutMillis;
    }

    public static ClientConfig load() {
        Properties file = new Properties();
        try (InputStream in = new FileInputStream(FILE)) {
            file.load(in);
        } catch (IOException missing) {
            // no client.properties: the defaults are used
        }
        return new ClientConfig(
                setting(file, "server.host", "localhost"),
                number(setting(file, "server.registryPort", String.valueOf(ContractInfo.DEFAULT_REGISTRY_PORT)), 1, 65535),
                setting(file, "server.serviceName", ContractInfo.DEFAULT_SERVICE_NAME),
                number(setting(file, "server.pollSeconds", "5"), 1, 3600),
                number(setting(file, "server.timeoutMillis", "10000"), 500, 600000));
    }

    private static String setting(Properties file, String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            value = file.getProperty(key);
        }
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    private static int number(String value, int min, int max) {
        try {
            int n = Integer.parseInt(value);
            if (n < min || n > max) {
                throw new IllegalArgumentException(value + " is not between " + min + " and " + max);
            }
            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a number: " + value, e);
        }
    }

    public String getHost() {
        return host;
    }

    public int getRegistryPort() {
        return registryPort;
    }

    public String getServiceName() {
        return serviceName;
    }

    public int getPollSeconds() {
        return pollSeconds;
    }

    public int getTimeoutMillis() {
        return timeoutMillis;
    }
}
