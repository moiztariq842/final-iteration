package edu.persianlearningapp.verification;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.client.PersianLearningFacadeRmiClient;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RmiConnector;
import edu.persianlearningapp.contract.ContractInfo;
import edu.persianlearningapp.dto.ServerStatusDTO;
import org.junit.jupiter.api.Test;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Client-side failure handling with hand-written remote stubs (AR-FH-01/02/09, AR-CL-09/10):
 * transport failures and business failures are distinct, and nothing is retried automatically.
 */
class ClientGatewayFailureTest {

    private static ServerStatusDTO status() {
        return new ServerStatusDTO(ContractInfo.VERSION, 1L, 1L);
    }

    @Test
    void missingBindingIsATransportFailure() {
        RmiConnector connector = new RmiConnector(() -> {
            throw new NotBoundException("PersianLearningService");
        }, "missing");
        assertThrows(RemoteAccessException.class, connector::connect);
    }

    @Test
    void versionMismatchIsABusinessFailureNotATransportFailure() {
        RmiConnector connector = new RmiConnector(() -> Stubs.remoteFacade((method, args) -> {
            if (method.getName().equals("connect")) {
                throw new BusinessException("contract", "version mismatch",
                        BusinessException.Kind.VALIDATION, null);
            }
            return Stubs.neutral(method);
        }), "mismatch");
        BusinessException error = assertThrows(BusinessException.class, connector::connect);
        assertEquals(BusinessException.Kind.VALIDATION, error.getKind());
    }

    @Test
    void transportFailureIsNotRetriedAutomatically() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        RmiConnector connector = new RmiConnector(() -> Stubs.remoteFacade((method, args) -> {
            if (method.getName().equals("connect")) {
                return status();
            }
            calls.incrementAndGet();
            throw new RemoteException("link down");
        }), "flaky");
        PersianLearningFacadeRmiClient gateway = new PersianLearningFacadeRmiClient(connector,
                new LearningEventSource());

        assertThrows(RemoteAccessException.class, () -> gateway.getAllChapters());
        assertEquals(1, calls.get(), "a state-changing or read call must not be repeated silently");
    }

    @Test
    void businessFailureReachesTheCallerUnchanged() throws Exception {
        RmiConnector connector = new RmiConnector(() -> Stubs.remoteFacade((method, args) -> {
            if (method.getName().equals("connect")) {
                return status();
            }
            throw new BusinessException("chapterId", "Chapter not found");
        }), "business");
        PersianLearningFacadeRmiClient gateway = new PersianLearningFacadeRmiClient(connector,
                new LearningEventSource());

        BusinessException error = assertThrows(BusinessException.class, () -> gateway.getChapter("x"));
        assertTrue(error.getMessage().contains("Chapter not found"));
    }

    @Test
    void reconnectRecoversAfterTheServerComesBack() throws Exception {
        AtomicInteger lookups = new AtomicInteger();
        RmiConnector connector = new RmiConnector(() -> {
            if (lookups.incrementAndGet() == 1) {
                throw new RemoteException("server down");
            }
            return Stubs.remoteFacade((method, args) -> method.getName().equals("connect")
                    ? status() : Stubs.neutral(method));
        }, "recover");

        assertThrows(RemoteAccessException.class, connector::connect);
        ServerStatusDTO recovered = connector.connect();
        assertEquals(ContractInfo.VERSION, recovered.getContractVersion());
        assertEquals(2, lookups.get());
    }
}
