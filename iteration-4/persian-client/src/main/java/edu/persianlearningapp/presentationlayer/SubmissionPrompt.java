package edu.persianlearningapp.presentationlayer;

import java.awt.Component;
import java.util.List;

/**
 * The two questions the exercise screen asks the learner (UC-11). Behind an interface so the
 * screen can be tested without dialogs (NFR-MT-03): the application uses DialogSubmissionPrompt,
 * the tests a stub that answers automatically.
 */
interface SubmissionPrompt {

    /**
     * FR-EA-08, FR-EA-09: confirm the submission; when questions are unanswered they are named and
     * the learner can return to the exercise or submit anyway.
     *
     * @param unansweredNumbers the numbers (1 = first) of the unanswered questions, maybe empty
     * @return true to submit, false to return to the exercise (FR-EA-10)
     */
    boolean confirmSubmission(Component parent, List<Integer> unansweredNumbers);

    /** @return true when the learner really wants to leave the exercise (the answers are not kept) */
    boolean confirmLeave(Component parent);
}
