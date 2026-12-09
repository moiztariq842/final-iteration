package edu.persianlearningapp.verification;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RmiConnector;
import edu.persianlearningapp.contract.ContractInfo;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ServerStatusDTO;
import edu.persianlearningapp.server.PersianLearningServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real RMI registry and server on localhost: lookup, handshake, failures, restart (AR-SV, AR-FH, NFR-RL). */
class RmiIntegrationTest {

    private static final String NAME = ContractInfo.DEFAULT_SERVICE_NAME;

    private int registryPort;
    private int servicePort;
    private PersianLearningServer server;

    @BeforeEach
    void startServer() throws Exception {
        registryPort = Stubs.freePort();
        servicePort = Stubs.freePort();
        server = RmiTestSupport.server(RmiTestSupport.echoingFacade(), registryPort, servicePort, NAME);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop();
    }

    @Test
    void clientConnectsAndReceivesTheContractVersion() throws Exception {
        ServerStatusDTO status = new RmiConnector(() -> RmiTestSupport.lookup(registryPort, NAME),
                "test").connect();
        assertEquals(ContractInfo.VERSION, status.getContractVersion());
    }

    @Test
    void gatewayReturnsServerDataThroughTheRemoteBoundary() throws Exception {
        ChapterDTO chapter = RmiTestSupport.gateway(registryPort, NAME).getChapter("ch-42");
        assertEquals("ch-42", chapter.getId());
        assertEquals("Chapter ch-42", chapter.getTitle());
    }

    @Test
    void serverRefusesAClientWithAnotherContractVersion() throws Exception {
        BusinessException refused = assertThrows(BusinessException.class,
                () -> RmiTestSupport.lookup(registryPort, NAME).connect("0.0-old"));
        assertEquals(BusinessException.Kind.VALIDATION, refused.getKind());
        assertTrue(refused.getMessage().contains(ContractInfo.VERSION));
    }

    @Test
    void absentServiceNameIsReportedAsATransportFailure() {
        RmiConnector connector = new RmiConnector(() -> RmiTestSupport.lookup(registryPort, "NoSuchService"),
                "absent");
        assertThrows(RemoteAccessException.class, connector::connect);
    }

    @Test
    void wrongRegistryPortIsReportedAsATransportFailure() throws Exception {
        int nothingListening = Stubs.freePort();
        RmiConnector connector = new RmiConnector(() -> RmiTestSupport.lookup(nothingListening, NAME), "closed");
        assertThrows(RemoteAccessException.class, connector::connect);
    }

    @Test
    void stoppedServerIsReportedAsATransportFailureAndClientStaysUp() throws Exception {
        server.stop();
        assertThrows(RemoteAccessException.class,
                () -> RmiTestSupport.gateway(registryPort, NAME).getChapter("ch-1"));
        assertFalse(server.isRunning());
    }

    @Test
    void serverCanRestartAndAClientCanReconnect() throws Exception {
        server.stop();
        RmiTestSupport.awaitPortsFree(registryPort, servicePort);
        server = RmiTestSupport.server(RmiTestSupport.echoingFacade(), registryPort, servicePort, NAME);
        server.start();
        ChapterDTO chapter = RmiTestSupport.gateway(registryPort, NAME).getChapter("after-restart");
        assertEquals("after-restart", chapter.getId());
    }

    @Test
    void businessErrorsReachTheClientWithTheirMessage() throws Exception {
        PersianLearningServer strict = RmiTestSupport.server(
                Stubs.businessFacade((method, args) -> {
                    if (method.getName().equals("getChapter")) {
                        throw new BusinessException("chapterId", "Chapter not found");
                    }
                    return Stubs.neutral(method);
                }), registryPort, servicePort, NAME);
        server.stop();
        RmiTestSupport.awaitPortsFree(registryPort, servicePort);
        strict.start();
        try {
            BusinessException error = assertThrows(BusinessException.class,
                    () -> RmiTestSupport.gateway(registryPort, NAME).getChapter("missing"));
            assertTrue(error.getMessage().contains("Chapter not found"));
        } finally {
            strict.stop();
        }
    }

    @Test
    void unexpectedServerErrorsDoNotLeakInternalDetails() throws Exception {
        PersianLearningServer leaky = RmiTestSupport.server(
                Stubs.businessFacade((method, args) -> {
                    if (method.getName().equals("getChapter")) {
                        throw new IllegalStateException("SQL: select * from users where password='hunter2'");
                    }
                    return Stubs.neutral(method);
                }), registryPort, servicePort, NAME);
        server.stop();
        RmiTestSupport.awaitPortsFree(registryPort, servicePort);
        leaky.start();
        try {
            BusinessException error = assertThrows(BusinessException.class,
                    () -> RmiTestSupport.gateway(registryPort, NAME).getChapter("x"));
            assertEquals(BusinessException.Kind.SERVER, error.getKind());
            assertFalse(error.getMessage().contains("hunter2"), "password must not reach the client");
            assertNull(error.getCause(), "no server-side cause may cross the boundary");
        } finally {
            leaky.stop();
        }
    }
}
