package edu.persianlearningapp.businesslayer;

/**
 * The three states of an exercise attempt (SRS 7.3 "submission-confirmation state"), as seen from
 * outside. Each value matches one AttemptState class.
 */
public enum AttemptStatus {

    /** The learner is answering and may move between questions (FR-EA-06). */
    ANSWERING,
    /** Submit was pressed; waiting for the learner to confirm or cancel (FR-EA-08 to FR-EA-10). */
    CONFIRMING_SUBMISSION,
    /** Confirmed and evaluated; the responses can no longer change (BR-15). */
    SUBMITTED
}
