package edu.persianlearningapp.businesslayer;

/**
 * OBSERVER PATTERN - the concrete subject (like WeatherStation in the course notes).
 *
 * The BusinessFacade owns one LearningEventSource and publishes an event after every
 * successful change (chapter created, question saved, ...). Every registered observer
 * (the screens) is then notified and pulls the event with getLastEvent().
 * So the business layer never needs to know which screens exist.
 */
public class LearningEventSource extends Observable {

    private LearningEvent lastEvent;

    /** Stores the event and notifies all observers. */
    public void publish(LearningEvent event) {
        this.lastEvent = event;
        notifyObservers();
    }

    /** Accessor used by observers to pull what changed. */
    public LearningEvent getLastEvent() {
        return lastEvent;
    }

    /** Passes this subject to the observer so it can pull the event. */
    @Override
    protected void dispatch(Observer observer) {
        observer.update(this);
    }
}
