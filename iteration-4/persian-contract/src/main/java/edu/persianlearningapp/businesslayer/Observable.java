package edu.persianlearningapp.businesslayer;

import java.util.ArrayList;
import java.util.List;

/**
 * OBSERVER PATTERN - abstract base class for subjects (as in the course notes).
 * It owns the observer list and the notification loop; a concrete subject extends it
 * and decides in dispatch() what to pass to each observer.
 */
public abstract class Observable {

    /** The registered observers. */
    private final List<Observer> observers = new ArrayList<Observer>();

    /** True while a notification is in progress. */
    private boolean notifying = false;

    /** Observers removed during a notification are collected here and removed afterwards. */
    private final List<Observer> pendingRemovals = new ArrayList<Observer>();

    /** Registers an observer. Registering the same observer twice is ignored. */
    public void addObserver(Observer observer) {
        if (observer == null) {
            throw new NullPointerException("observer");
        }
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /** Unregisters an observer. Does nothing if it is not registered. */
    public void removeObserver(Observer observer) {
        if (notifying) {
            pendingRemovals.add(observer);
        } else {
            observers.remove(observer);
        }
    }

    /** @return the number of registered observers */
    public int countObservers() {
        return observers.size();
    }

    /** Removes all observers. */
    public void clearObservers() {
        observers.clear();
    }

    /**
     * Notifies every registered observer. Subclasses call this after changing their state.
     * It loops over a copy of the list, so an observer may add or remove observers safely.
     * An exception in one observer does not stop the others from being notified.
     */
    protected void notifyObservers() {
        notifying = true;
        try {
            List<Observer> snapshot = new ArrayList<Observer>(observers);
            for (Observer observer : snapshot) {
                try {
                    dispatch(observer);
                } catch (RuntimeException e) {
                    System.err.println("An observer failed: " + e);
                }
            }
        } finally {
            notifying = false;
            if (!pendingRemovals.isEmpty()) {
                observers.removeAll(pendingRemovals);
                pendingRemovals.clear();
            }
        }
    }

    /**
     * Sends the notification to one observer. The concrete subject decides what to pass.
     *
     * @param observer the observer to notify
     */
    protected abstract void dispatch(Observer observer);
}
