package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.BusinessFacade;
import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.dataaccesslayer.AbstractDAOFactory;
import edu.persianlearningapp.dataaccesslayer.DALFacade;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.IDAOFactory;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Starting point of the application. main() is the ONLY place where the layers are
 * connected (dependency injection), exactly like Main in the course notes:
 *
 *   1. AbstractDAOFactory.getInstance()  -> the factory chosen in config.properties
 *   2. factory.createXxxDAO()            -> the DAOs
 *   3. new DALFacade(DAOs)               -> data access facade
 *   4. new BusinessFacade(dalFacade)     -> facade controller (creates the BOs)
 *   5. new MainFrame(businessFacade)     -> the screens
 *
 * No other class creates a DAO, a factory or a facade, so every layer depends only
 * on abstractions (Dependency Inversion Principle).
 */
public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                start();
            }
        });
    }

    private static void start() {
        UiStyle.installTheme();                             // Iteration 3: one dark theme for the whole application

        IBusinessFacade businessFacade;
        try {
            IDAOFactory factory = AbstractDAOFactory.getInstance();
            IDALFacade dalFacade = new DALFacade(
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
            businessFacade = new BusinessFacade(dalFacade);
        } catch (IllegalStateException e) {
            showStartupError("config.properties میں ڈیٹا فیکٹری درست نہیں۔\n"
                    + "(The DAO factory in config.properties could not be loaded.)\n\n" + e.getMessage());
            return;
        }

        try {
            businessFacade.getAllChapters(); // checks the database before opening the window
        } catch (BusinessException e) {
            showStartupError(e.getMessage() + "\n\nMySQL چل رہا ہے اور db.properties درست ہے، یہ چیک کریں۔\n"
                    + "(Make sure MySQL is running and db.properties has the right user and password.)");
            return;
        }

        new MainFrame(businessFacade).setVisible(true);
    }

    private static void showStartupError(String message) {
        JOptionPane.showMessageDialog(null, message, "ڈیٹا بیس — Database", JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }
}
