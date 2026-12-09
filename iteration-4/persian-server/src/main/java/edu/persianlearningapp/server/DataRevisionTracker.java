package edu.persianlearningapp.server;

import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.businesslayer.Observer;

import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-02, Wabil Rehman): OBSERVER on the server's BusinessFacade.
 *
 * Observers cannot be called across RMI (a Swing screen is not a remote object), so the server keeps just a
 * counter: every successful change by ANY client raises the data revision by one. Clients poll it
 * (getServerStatus) and mark their screens as stale when it moved since they last loaded - see the client's
 * ConnectionStatusBar. AtomicLong because RMI threads change it at the same time.
 */
public class DataRevisionTracker implements Observer {

    private static final Logger LOG = Logger.getLogger(DataRevisionTracker.class.getName());

    private final AtomicLong revision = new AtomicLong();

    @Override
    public void update(LearningEventSource source) {
        long now = revision.incrementAndGet();
        LOG.info("Data changed (revision " + now + "): " + source.getLastEvent());
    }

    public long current() {
        return revision.get();
    }
}
