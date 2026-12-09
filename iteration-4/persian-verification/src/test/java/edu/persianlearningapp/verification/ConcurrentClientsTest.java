package edu.persianlearningapp.verification;

import edu.persianlearningapp.client.PersianLearningFacadeRmiClient;
import edu.persianlearningapp.contract.ContractInfo;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.server.PersianLearningServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Four simultaneous classroom clients (AR-CC-01, AR-CC-06): no client sees another client's data. */
class ConcurrentClientsTest {

    private static final int CLIENTS = 4;
    private static final int CALLS_PER_CLIENT = 25;

    private int registryPort;
    private int servicePort;
    private PersianLearningServer server;

    @BeforeEach
    void startServer() throws Exception {
        registryPort = Stubs.freePort();
        servicePort = Stubs.freePort();
        server = RmiTestSupport.server(RmiTestSupport.echoingFacade(), registryPort, servicePort,
                ContractInfo.DEFAULT_SERVICE_NAME);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop();
    }

    @Test
    void fourClientsReadConcurrentlyAndGetOnlyTheirOwnAnswers() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(CLIENTS);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int c = 0; c < CLIENTS; c++) {
                final String clientId = "client-" + c;
                results.add(pool.submit((Callable<Integer>) () -> {
                    PersianLearningFacadeRmiClient gateway = RmiTestSupport.gateway(registryPort,
                            ContractInfo.DEFAULT_SERVICE_NAME);
                    int matching = 0;
                    for (int i = 0; i < CALLS_PER_CLIENT; i++) {
                        String requested = clientId + "-" + i;
                        ChapterDTO answer = gateway.getChapter(requested);
                        if (requested.equals(answer.getId())) {
                            matching++;
                        }
                    }
                    return matching;
                }));
            }
            int total = 0;
            for (Future<Integer> result : results) {
                total += result.get();
            }
            assertEquals(CLIENTS * CALLS_PER_CLIENT, total, "every answer must match the request that caused it");
        } finally {
            pool.shutdownNow();
        }
    }
}
