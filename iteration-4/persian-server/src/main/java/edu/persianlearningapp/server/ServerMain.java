package edu.persianlearningapp.server;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dataaccesslayer.AbstractDAOFactory;
import edu.persianlearningapp.dataaccesslayer.DALFacade;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.IDAOFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.rmi.RemoteException;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-02, Wabil Rehman): COMPOSITION ROOT OF THE SERVER (server.jar).
 *
 * It builds exactly what the Iteration 3 App built - factory, DAOs, DALFacade, BusinessFacade - but instead
 * of opening a window it publishes the facade over RMI. The business and data layers did not change for this.
 *   1. read server.properties (ports, host name, service name) and set up logging
 *   2. build the local layers and check the database once
 *   3. start the RMI server (registry + exported service)
 *   4. run until "stop" is typed or the process is stopped (Ctrl+C) - both shut down gracefully
 */
public final class ServerMain {

    private static final Logger LOG = Logger.getLogger(ServerMain.class.getName());

    private ServerMain() {
    }

    public static void main(String[] args) {
        ServerLogging.install();
        ServerConfig config;
        try {
            config = ServerConfig.load();
        } catch (IllegalArgumentException e) {
            LOG.severe("server.properties is not valid: " + e.getMessage());
            System.exit(1);
            return;
        }

        IBusinessFacade facade;
        try {
            facade = new BusinessFacade(createDALFacade());
            facade.getAllChapters();                                          // checks the database once
        } catch (IllegalStateException e) {
            LOG.severe("The DAO factory in config.properties could not be loaded: " + e.getMessage());
            System.exit(1);
            return;
        } catch (BusinessException e) {
            LOG.severe("The database is not reachable. Start MySQL and check db.properties. ("
                    + e.getMessage().replace('\n', ' ') + ")");
            System.exit(1);
            return;
        }

        final PersianLearningServer server = new PersianLearningServer(facade, config);
        try {
            server.start();
        } catch (RemoteException e) {
            LOG.severe("The RMI server could not start (is port " + config.getRegistryPort() + " or "
                    + config.getServicePort() + " already used by another program?): " + e.getMessage());
            System.exit(1);
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "shutdown"));   // Ctrl+C, window closed
        LOG.info("Type 'stop' and press Enter to shut the server down.");
        waitForStopCommand();
        server.stop();
        System.exit(0);
    }

    /** Same wiring as the Iteration 3 App: the factory named in config.properties makes every DAO. */
    static IDALFacade createDALFacade() {
        IDAOFactory factory = AbstractDAOFactory.getInstance();
        return new DALFacade(
                // Iteration 1
                factory.createChapterDAO(),
                factory.createComponentDAO(),
                factory.createComponentContentDAO(),
                factory.createGlossaryDAO(),
                // UC-05 (Moiz Tariq)
                factory.createMultipleChoiceQuestionDAO(),
                // UC-06 (Wabil Rehman)
                factory.createVocabularyMatchingQuestionDAO(),
                // UC-07 (Haroon Noor)
                factory.createSentenceCompletionQuestionDAO(),
                // UC-08 (Muhammad Ahmed)
                factory.createTranslationQuestionDAO(),
                // UC-09 (Muhammad Ahmed)
                factory.createPersianTypingQuestionDAO(),
                // Iteration 2 common
                factory.createExerciseConfigurationDAO(),
                factory.createQuestionDAO());
    }

    private static void waitForStopCommand() {
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
        try {
            String line;
            while ((line = console.readLine()) != null) {
                if ("stop".equalsIgnoreCase(line.trim()) || "quit".equalsIgnoreCase(line.trim())) {
                    return;
                }
            }
            // no console (started in the background): keep serving until the process is stopped
            Thread.currentThread().join();
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
