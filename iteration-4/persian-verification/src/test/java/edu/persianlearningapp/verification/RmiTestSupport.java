package edu.persianlearningapp.verification;

import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.client.PersianLearningFacadeRmiClient;
import edu.persianlearningapp.client.RmiConnector;
import edu.persianlearningapp.contract.RemotePersianLearningFacade;
import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.server.PersianLearningServer;
import edu.persianlearningapp.server.ServerConfig;

import java.io.IOException;
import java.net.ServerSocket;
import java.rmi.NotBoundException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/** Shared setup for tests that run a real RMI registry and server on localhost. */
final class RmiTestSupport {

    static final String HOST = "localhost";

    private RmiTestSupport() {
    }

    /** A facade whose getChapter echoes the requested id, so each caller can check its own answer. */
    static IBusinessFacade echoingFacade() {
        return Stubs.businessFacade((method, args) -> {
            if (method.getName().equals("getChapter")) {
                String id = (String) args[0];
                return new ChapterDTO(id, "Chapter " + id);
            }
            return Stubs.neutral(method);
        });
    }

    static PersianLearningServer server(IBusinessFacade facade, int registryPort, int servicePort, String name) {
        return new PersianLearningServer(facade, new ServerConfig(HOST, registryPort, servicePort, name));
    }

    /**
     * RMI releases a listening port a moment after stop() returns (the socket is closed in the background),
     * so a server started again in the same JVM must wait for its ports. A real restart is a new process.
     */
    static void awaitPortsFree(int... ports) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000;
        for (int port : ports) {
            while (!isFree(port)) {
                if (System.currentTimeMillis() > deadline) {
                    throw new IllegalStateException("port " + port + " was not released after stop()");
                }
                Thread.sleep(100);
            }
        }
    }

    private static boolean isFree(int port) {
        try (ServerSocket probe = new ServerSocket(port)) {
            return true;
        } catch (IOException busy) {
            return false;
        }
    }

    /** The stub a real client gets from the registry. */
    static RemotePersianLearningFacade lookup(int registryPort, String name)
            throws java.rmi.RemoteException, NotBoundException {
        Registry registry = LocateRegistry.getRegistry(HOST, registryPort);
        return (RemotePersianLearningFacade) registry.lookup(name);
    }

    /** A full client gateway pointed at the given registry, the same way ClientMain wires it. */
    static PersianLearningFacadeRmiClient gateway(int registryPort, String name) {
        RmiConnector connector = new RmiConnector(() -> lookup(registryPort, name),
                HOST + ":" + registryPort + "/" + name);
        return new PersianLearningFacadeRmiClient(connector, new LearningEventSource());
    }
}
