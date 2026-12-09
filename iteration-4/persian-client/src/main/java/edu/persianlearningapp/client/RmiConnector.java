package edu.persianlearningapp.client;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.contract.ContractInfo;
import edu.persianlearningapp.contract.RemotePersianLearningFacade;
import edu.persianlearningapp.dto.ServerStatusDTO;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-03, Haroon Noor): finds the server - LocateRegistry.getRegistry(host, port).lookup(name) -
 * and checks that both sides use the same contract version (handshake: connect(ContractInfo.VERSION)).
 *
 * The object it returns is the RMI STUB: a dynamic PROXY made by Java at run time that implements
 * RemotePersianLearningFacade and sends every call over the network. It keeps the stub and can look it up
 * again (reconnect) after the server was restarted or the network came back.
 */
public class RmiConnector {

    private static final Logger LOG = Logger.getLogger(RmiConnector.class.getName());

    /** Looks up a stub; replaceable in tests so no registry is needed. */
    public interface Lookup {
        RemotePersianLearningFacade lookup() throws RemoteException, NotBoundException;
    }

    private final Lookup lookup;
    private final String description;
    private volatile RemotePersianLearningFacade stub;

    public RmiConnector(ClientConfig config) {
        this(() -> {
            Registry registry = LocateRegistry.getRegistry(config.getHost(), config.getRegistryPort());
            return (RemotePersianLearningFacade) registry.lookup(config.getServiceName());
        }, config.getHost() + ":" + config.getRegistryPort() + "/" + config.getServiceName());
    }

    public RmiConnector(Lookup lookup, String description) {
        this.lookup = lookup;
        this.description = description;
    }

    /**
     * Looks the service up and shakes hands. Transport problems become RemoteAccessException; a contract
     * version the server refuses comes back as a BusinessException.
     */
    public synchronized ServerStatusDTO connect() throws BusinessException {
        RemotePersianLearningFacade found;
        try {
            found = lookup.lookup();
        } catch (NotBoundException e) {
            throw new RemoteAccessException("lookup", new RemoteException(
                    "Nothing is bound as " + description + " - is the server started with the same service name?", e));
        } catch (RemoteException e) {
            throw new RemoteAccessException("lookup", e);
        }
        ServerStatusDTO status;
        try {
            status = found.connect(ContractInfo.VERSION);
        } catch (RemoteException e) {
            throw new RemoteAccessException("connect", e);
        }
        stub = found;
        LOG.info("Connected to " + description + " (contract " + status.getContractVersion()
                + ", stub class " + found.getClass().getName() + ")");
        return status;
    }

    /** Throws away the old stub and connects again. */
    public void reconnect() throws BusinessException {
        stub = null;
        connect();
    }

    /** The current stub; connects first if there is none yet. */
    public RemotePersianLearningFacade stub() throws BusinessException {
        RemotePersianLearningFacade current = stub;
        if (current == null) {
            connect();
            current = stub;
        }
        return current;
    }

    public String describe() {
        return description;
    }
}
