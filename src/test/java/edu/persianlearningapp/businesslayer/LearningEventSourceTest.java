package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OBSERVER PATTERN - tests for Observable / LearningEventSource (behaviour from the course notes).
 */
class LearningEventSourceTest {

    private LearningEventSource source;

    /** A hand-written observer that remembers what it was told. */
    private static class RecordingObserver implements Observer {
        final List<LearningEvent> received = new ArrayList<LearningEvent>();

        @Override
        public void update(LearningEventSource subject) {
            received.add(subject.getLastEvent());   // pull style: ask the subject for the event
        }
    }

    @BeforeEach
    void setUp() {
        source = new LearningEventSource();
    }

    @Test
    void publish_notifiesEveryObserver_whichPullsTheEvent() {
        RecordingObserver first = new RecordingObserver();
        RecordingObserver second = new RecordingObserver();
        source.addObserver(first);
        source.addObserver(second);
        LearningEvent event = new LearningEvent(LearningEvent.Kind.QUESTIONS_CHANGED, "ch-1",
                ExerciseType.TRANSLATION);

        source.publish(event);

        assertSame(event, first.received.get(0));
        assertSame(event, second.received.get(0));
        assertSame(event, source.getLastEvent());
    }

    @Test
    void addingTheSameObserverTwice_isIgnored() {
        RecordingObserver observer = new RecordingObserver();
        source.addObserver(observer);
        source.addObserver(observer);

        source.publish(new LearningEvent(LearningEvent.Kind.CHAPTER_ADDED, "ch-1", null));

        assertEquals(1, source.countObservers());
        assertEquals(1, observer.received.size());
    }

    @Test
    void removedObserver_isNotNotifiedAnymore() {
        RecordingObserver observer = new RecordingObserver();
        source.addObserver(observer);
        source.removeObserver(observer);

        source.publish(new LearningEvent(LearningEvent.Kind.CHAPTER_ADDED, "ch-1", null));

        assertTrue(observer.received.isEmpty());
        assertEquals(0, source.countObservers());
    }

    @Test
    void clearObservers_removesAll() {
        source.addObserver(new RecordingObserver());
        source.addObserver(new RecordingObserver());

        source.clearObservers();

        assertEquals(0, source.countObservers());
    }

    @Test
    void observerRemovingItselfDuringNotification_isRemovedAfterwards_andOthersStillNotified() {
        final RecordingObserver other = new RecordingObserver();
        Observer removesItself = new Observer() {
            @Override
            public void update(LearningEventSource subject) {
                subject.removeObserver(this);
            }
        };
        source.addObserver(removesItself);
        source.addObserver(other);

        source.publish(new LearningEvent(LearningEvent.Kind.CHAPTER_ADDED, "ch-1", null));

        assertEquals(1, other.received.size());
        assertEquals(1, source.countObservers());
    }

    @Test
    void failingObserver_doesNotStopTheOtherObservers() {
        RecordingObserver healthy = new RecordingObserver();
        source.addObserver(new Observer() {
            @Override
            public void update(LearningEventSource subject) {
                throw new IllegalStateException("broken screen");
            }
        });
        source.addObserver(healthy);

        source.publish(new LearningEvent(LearningEvent.Kind.CHAPTER_ADDED, "ch-1", null));

        assertEquals(1, healthy.received.size());
    }

    @Test
    void nullObserver_isRejected() {
        assertThrows(NullPointerException.class, () -> source.addObserver(null));
    }

    @Test
    void event_concernsItsOwnChapter_orAnyChapterWhenUnknown() {
        assertTrue(new LearningEvent(LearningEvent.Kind.CONTENT_CHANGED, null, null).concernsChapter("x"));
        assertTrue(new LearningEvent(LearningEvent.Kind.CHAPTER_RENAMED, "x", null).concernsChapter("x"));
        assertTrue(!new LearningEvent(LearningEvent.Kind.CHAPTER_RENAMED, "y", null).concernsChapter("x"));
    }
}
