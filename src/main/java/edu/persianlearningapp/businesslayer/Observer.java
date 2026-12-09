package edu.persianlearningapp.businesslayer;

/**
 * OBSERVER PATTERN - the contract every observer fulfils (pull style, as in the course notes).
 *
 * The subject calls update() and passes itself, so the observer can ask it for what it needs
 * (here: the last LearningEvent). Screens implement this interface to refresh themselves
 * whenever data changes in the business layer.
 */
public interface Observer {

    /**
     * Called by the subject whenever its state changes.
     *
     * @param source the subject that changed, so the observer can read the event it needs
     */
    void update(LearningEventSource source);
}
