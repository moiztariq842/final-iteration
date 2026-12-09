package edu.persianlearningapp.server;

import edu.persianlearningapp.businesslayer.IBusinessFacade;

import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-02, Wabil Rehman): publishes one business facade over RMI and takes it down again.
 *
 * start(): wraps the facade in the RMI service adapter (exported on the fixed service port), creates the
 *          registry on the registry port and binds the service under its name - the order in the slides.
 * stop() : GRACEFUL SHUTDOWN - unbinds the name first (no new clients find it), lets calls that are
 *          running finish (up to a few seconds), then unexports the service and the registry.
 * ServerMain uses it with the MySQL layers; the tests use it with stub DAOs on spare ports.
 */
public class PersianLearningServer {

    private static final Logger LOG = Logger.getLogger(PersianLearningServer.class.getName());
    private static final long GRACE_MILLIS = 5000;

    private final IBusinessFacade facade;
    private final ServerConfig config;
    private final DataRevisionTracker revisions = new DataRevisionTracker();
    private Registry registry;
    private PersianLearningFacadeRmiService service;

    public PersianLearningServer(IBusinessFacade facade, ServerConfig config) {
        this.facade = facade;
        this.config = config;
    }

    public synchronized void start() throws RemoteException {
        // must be set BEFORE exporting: it is the address written into the stub that clients receive
        System.setProperty("java.rmi.server.hostname", config.getHostname());
        facade.addObserver(revisions);
        service = new PersianLearningFacadeRmiService(facade, revisions, config.getServicePort());
        try {
            registry = LocateRegistry.createRegistry(config.getRegistryPort());
            registry.rebind(config.getServiceName(), service);
        } catch (RemoteException e) {
            UnicastRemoteObject.unexportObject(service, true);
            facade.removeObserver(revisions);
            throw e;
        }
        LOG.info("Server ready: " + config);
    }

    public synchronized void stop() {
        if (registry == null) {
            return;
        }
        LOG.info("Shutting down: no new clients, waiting for running calls...");
        try {
            registry.unbind(config.getServiceName());
        } catch (RemoteException | NotBoundException e) {
            LOG.warning("Unbind failed: " + e.getMessage());
        }
        unexportGracefully(service);
        try {
            UnicastRemoteObject.unexportObject(registry, true);
        } catch (NoSuchObjectException alreadyGone) {
            // nothing to do
        }
        facade.removeObserver(revisions);
        registry = null;
        service = null;
        LOG.info("Server stopped.");
    }

    public synchronized boolean isRunning() {
        return registry != null;
    }

    public DataRevisionTracker getRevisions() {
        return revisions;
    }

    private static void unexportGracefully(PersianLearningFacadeRmiService service) {
        long deadline = System.currentTimeMillis() + GRACE_MILLIS;
        try {
            while (!UnicastRemoteObject.unexportObject(service, false)) {     // false = only if no call is running
                if (System.currentTimeMillis() > deadline) {
                    UnicastRemoteObject.unexportObject(service, true);
                    LOG.warning("Some calls were still running after " + GRACE_MILLIS + " ms and were stopped.");
                    return;
                }
                Thread.sleep(100);
            }
        } catch (NoSuchObjectException alreadyGone) {
            // nothing to do
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
