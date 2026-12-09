package edu.persianlearningapp.client;

import edu.persianlearningapp.businesslayer.LearningEvent;
import edu.persianlearningapp.businesslayer.LearningEventSource;

import javax.swing.SwingUtilities;
import java.lang.reflect.InvocationTargetException;

/**
 * Iteration 4 (WP-03): the client's event source. Remote calls finish on a SwingWorker thread, but observers
 * are Swing screens, which may only be touched on the Event Dispatch Thread (EDT). So every event is handed
 * to the EDT and published there; the calling thread waits, so the screens are refreshed before the call
 * returns - exactly the order the Iteration 3 screens expect.
 */
public class EdtLearningEventSource extends LearningEventSource {

    @Override
    public void publish(LearningEvent event) {
        if (SwingUtilities.isEventDispatchThread()) {
            super.publish(event);
            return;
        }
        try {
            SwingUtilities.invokeAndWait(() -> super.publish(event));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("A screen failed while refreshing", e.getCause());
        }
    }
}
