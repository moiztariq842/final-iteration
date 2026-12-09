package edu.persianlearningapp.client.exercise;

/**
 * The states of an exercise attempt (SRS 7.3 "submission-confirmation state"), as seen from
 * outside. Each value matches one AttemptState class.
 * Iteration 4 (WP-03): the attempt lives in the client, and a fourth state was added for a submission whose
 * reply from the server was lost (OUTCOME_UNKNOWN).
 */
public enum AttemptStatus {

    /** The learner is answering and may move between questions (FR-EA-06). */
    ANSWERING,
    /** Submit was pressed; waiting for the learner to confirm or cancel (FR-EA-08 to FR-EA-10). */
    CONFIRMING_SUBMISSION,
    /** Confirmed and evaluated; the responses can no longer change (BR-15). */
    SUBMITTED,
    /**
     * Iteration 4: the submission was sent but no reply came back (network failure). The responses are
     * kept and nothing is re-sent automatically; the learner may submit again or go back to answering.
     */
    OUTCOME_UNKNOWN
}
