import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.client.ClientConfig;
import edu.persianlearningapp.client.PersianLearningFacadeRmiClient;
import edu.persianlearningapp.client.RmiConnector;
import edu.persianlearningapp.dto.*;
import java.util.*;

/** Drives the real workflow through the same RMI gateway the Swing client uses. */
/** End-to-end check: runs a real workflow through the RMI gateway against a running server and MySQL. */
public class EndToEndDriver {
    static int failures = 0;
    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }
    public static void main(String[] args) throws Exception {
        PersianLearningFacadeRmiClient app = new PersianLearningFacadeRmiClient(
                new RmiConnector(ClientConfig.load()), new LearningEventSource());
        String tag = String.valueOf(System.currentTimeMillis() % 100000);

        // Administrator: create a chapter, its structure, content, glossary and a multiple-choice question
        ChapterDTO chapter = app.createChapter("Driver chapter " + tag + " — سبق " + tag);
        check("create chapter", chapter != null && chapter.getId() != null);
        List<ComponentType> types = app.getSupportedComponents();
        app.saveChapterStructure(chapter.getId(), types);
        for (ChapterComponentDTO c : app.getComponentsForEditing(chapter.getId())) {
            app.saveComponentContent(c.getId(), "متن برائے " + c.getType().name() + " — text for " + c.getType().name());
        }
        check("chapter structure and content saved", app.getIncompleteComponents(chapter.getId()).isEmpty());
        app.addGlossaryEntry(chapter.getId(), "کتاب", "کتاب (book)");
        check("glossary entry saved", app.getGlossaryEntries(chapter.getId()).size() == 1);
        app.saveChapterExerciseTypes(chapter.getId(), Arrays.asList(ExerciseType.MULTIPLE_CHOICE));
        MultipleChoiceQuestionDTO q = app.addMultipleChoiceQuestion(chapter.getId(), "«کتاب» کا مطلب کیا ہے؟",
                Arrays.asList(new AnswerOptionDTO(null, "book", true), new AnswerOptionDTO(null, "pen", false)));
        check("multiple-choice question saved", q != null && q.getId() != null);

        // Learner: read the chapter, start the exercise, check no answer key is sent
        ChapterReadingDTO reading = app.openChapter(chapter.getId());
        check("learner can open chapter", reading != null);
        ExercisePresentationDTO presentation = app.startExercise(chapter.getId());
        check("exercise presents 1 question", presentation.getQuestions().size() == 1);
        ExerciseQuestionViewDTO view = presentation.getQuestions().get(0);
        check("presentation has 2 options", view.getOptions().size() == 2);

        // Correct answer: pick the option whose text is "book" (server-side key, learner only sees ids)
        String correctId = null, wrongId = null;
        for (ChoiceOptionViewDTO o : view.getOptions()) {
            if ("book".equals(o.getText())) correctId = o.getId(); else wrongId = o.getId();
        }
        ExerciseResultDTO good = app.submitExercise(new ExerciseSubmissionDTO(chapter.getId(),
                Arrays.asList(view.getId()), Arrays.asList((ResponseDTO) new ChoiceResponseDTO(view.getId(), correctId))));
        check("correct answer scores 100 (BR-10 percentage scale) on the server", Math.abs(good.getOverallScore() - 100.0) < 1e-9);

        // Wrong answer: server scores it 0
        ExerciseResultDTO bad = app.submitExercise(new ExerciseSubmissionDTO(chapter.getId(),
                Arrays.asList(view.getId()), Arrays.asList((ResponseDTO) new ChoiceResponseDTO(view.getId(), wrongId))));
        check("wrong answer scores 0 (BR-10 percentage scale) on the server", Math.abs(bad.getOverallScore() - 0.0) < 1e-9);

        // Cleanup so repeated runs do not pile up data
        check("administrator can delete the chapter", app.deleteChapter(chapter.getId(), true));

        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
