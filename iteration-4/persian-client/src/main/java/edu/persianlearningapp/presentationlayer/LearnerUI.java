package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.client.exercise.ExerciseAttemptBO;
import edu.persianlearningapp.dto.ExerciseResultDTO;

import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.GridBagLayout;
import java.util.HashSet;
import java.util.Set;

/**
 * The learner area (Iteration 3): one screen at a time, in the order of the learner's work:
 *
 *   ChapterListUI (UC-10) -> ChapterReaderUI (UC-10) -> ExerciseUI (UC-11) -> ResultUI (UC-12)
 *
 * It implements LearnerNavigator, so each screen moves on without knowing the others (low coupling).
 * Each screen gets only the small business interface it needs (Interface Segregation); the facade
 * implements all of them.
 */
public class LearnerUI extends JPanel implements LearnerNavigator {

    private static final long serialVersionUID = 1L;
    private static final String LIST = "list";
    private static final String READER = "reader";
    private static final String EXERCISE = "exercise";
    private static final String RESULT = "result";
    private static final String UNAVAILABLE = "unavailable";

    private final CardLayout cards = new CardLayout();
    private final Set<String> installed = new HashSet<String>();
    private String shown = UNAVAILABLE;
    // UC-10 (Haroon Noor)
    private final ChapterListUI chapterListUI;
    private final ChapterReaderUI chapterReaderUI;
    // UC-11 (Wabil Rehman)
    private final ExerciseUI exerciseUI;
    // UC-12 (Moiz Tariq)
    private final ResultUI resultUI;

    public LearnerUI(IBusinessFacade facade) {
        setLayout(cards);
        setBackground(UiStyle.BACKGROUND);
        JPanel unavailable = new JPanel(new GridBagLayout());
        unavailable.setBackground(UiStyle.BACKGROUND);
        unavailable.add(UiStyle.label("یہ حصہ ابھی دستیاب نہیں — This part is not available yet.",
                UiStyle.SUBHEADING_FONT, UiStyle.MUTED_TEXT));
        add(unavailable, UNAVAILABLE);
        // UC-10 (Haroon Noor)
        chapterListUI = new ChapterListUI(facade, this);
        install(chapterListUI, LIST);
        chapterReaderUI = new ChapterReaderUI(facade, this);
        install(chapterReaderUI, READER);
        // UC-11 (Wabil Rehman)
        exerciseUI = new ExerciseUI(new ExerciseAttemptBO(facade), this);   // Iteration 4: one attempt per window
        install(exerciseUI, EXERCISE);
        // UC-12 (Moiz Tariq)
        resultUI = new ResultUI(facade, this);
        install(resultUI, RESULT);
    }

    @Override
    public void showChapterList() {
        chapterListUI.refresh();
        showCard(LIST);
    }

    @Override
    public void showChapter(String chapterId) {
        chapterReaderUI.open(chapterId);
        showCard(READER);
    }

    @Override
    public void showExercise(String chapterId) {
        exerciseUI.start(chapterId);
        showCard(EXERCISE);
    }

    @Override
    public void showResult(ExerciseResultDTO result) {
        resultUI.show(result);
        showCard(RESULT);
    }

    /**
     * Iteration 4: reloads the list or the open chapter after data changed on the server. An exercise or a
     * result on view is left alone, so no answer is lost.
     */
    public void refreshIfBrowsing() {
        if (LIST.equals(shown)) {
            chapterListUI.refresh();
        } else if (READER.equals(shown)) {
            chapterReaderUI.reload();
        }
    }

    /** The name of the learner screen on view (for tests). */
    String getShownScreen() {
        return shown;
    }

    private void install(JPanel screen, String name) {
        add(screen, name);
        installed.add(name);
    }

    private void showCard(String name) {
        shown = installed.contains(name) ? name : UNAVAILABLE;
        cards.show(this, shown);
    }
}
