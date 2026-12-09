package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the facade controller connects the use cases correctly:
 * UI -> BusinessFacade -> BOs -> DALFacade -> (stub) DAOs.
 * (Each Iteration 2 use case tests its own facade methods in its own test class.)
 */
class BusinessFacadeTest {

    private StubDAOFactory stubs;
    private IBusinessFacade facade;

    @BeforeEach
    void setUp() {
        stubs = new StubDAOFactory();
        facade = new BusinessFacade(stubs.createDALFacade());
    }

    @Test
    void fullFlow_createConfigureFillAndDelete() throws Exception {
        ChapterDTO chapter = facade.createChapter("درس اول");
        List<ChapterComponentDTO> structure = facade.saveChapterStructure(chapter.getId(),
                Arrays.asList(ComponentType.PERSIAN_DIALOGUE, ComponentType.GLOSSARY));
        facade.saveComponentContent(structure.get(0).getId(), "سلام");
        facade.saveComponentContent(structure.get(1).getId(), "سلام = سلام");
        facade.addGlossaryEntry(chapter.getId(), "سلام", "سلام / آداب");

        assertTrue(facade.isChapterComplete(chapter.getId()));

        facade.deleteChapter(chapter.getId(), true);

        assertTrue(facade.getAllChapters().isEmpty());
        assertTrue(stubs.componentDAO.rows.isEmpty());
        assertTrue(stubs.contentDAO.rows.isEmpty());
        assertTrue(stubs.glossaryDAO.rows.isEmpty());
    }

    @Test
    void exerciseTypes_canBeSelectedThroughTheFacade() throws Exception {
        ChapterDTO chapter = facade.createChapter("درس دوم");

        facade.saveChapterExerciseTypes(chapter.getId(),
                Arrays.asList(ExerciseType.TRANSLATION, ExerciseType.MULTIPLE_CHOICE));

        assertEquals(Arrays.asList(ExerciseType.MULTIPLE_CHOICE, ExerciseType.TRANSLATION),
                facade.getChapterExerciseTypes(chapter.getId()));
        assertEquals(5, facade.getSupportedExerciseTypes().size());   // Iteration 3 adds Persian typing
    }

    @Test
    void facadeReturnsSameValidationErrorsAsBOs() {
        BusinessException e = assertThrows(BusinessException.class, () -> facade.createChapter(""));
        assertEquals("title", e.getField());
    }

    @Test
    void constructor_rejectsMissingDALFacade() {
        assertThrows(IllegalArgumentException.class, () -> new BusinessFacade(null));
    }

    // ---------- OBSERVER: the facade tells its observers about every successful change ----------

    @Test
    void chapterChanges_arePublishedToObservers() throws Exception {
        List<LearningEvent> events = observe();

        ChapterDTO chapter = facade.createChapter("درس");
        facade.renameChapter(chapter.getId(), "درس اول");
        facade.deleteChapter(chapter.getId(), true);

        assertEquals(Arrays.asList(LearningEvent.Kind.CHAPTER_ADDED, LearningEvent.Kind.CHAPTER_RENAMED,
                LearningEvent.Kind.CHAPTER_DELETED), kinds(events));
        assertEquals(chapter.getId(), events.get(0).getChapterId());
    }

    @Test
    void failedOrCancelledChanges_areNotPublished() throws Exception {
        ChapterDTO chapter = facade.createChapter("درس");
        List<LearningEvent> events = observe();

        assertThrows(BusinessException.class, () -> facade.createChapter("  "));
        facade.deleteChapter(chapter.getId(), false);

        assertTrue(events.isEmpty());
    }

    @Test
    void structureContentGlossaryAndExerciseTypeChanges_arePublished() throws Exception {
        ChapterDTO chapter = facade.createChapter("درس");
        List<LearningEvent> events = observe();

        List<ChapterComponentDTO> structure = facade.saveChapterStructure(chapter.getId(),
                Arrays.asList(ComponentType.EXAMPLES));
        facade.saveComponentContent(structure.get(0).getId(), "مثال");
        facade.addGlossaryEntry(chapter.getId(), "سلام", "سلام");
        facade.saveChapterExerciseTypes(chapter.getId(), Arrays.asList(ExerciseType.TRANSLATION));

        assertEquals(Arrays.asList(LearningEvent.Kind.STRUCTURE_CHANGED, LearningEvent.Kind.CONTENT_CHANGED,
                LearningEvent.Kind.GLOSSARY_CHANGED, LearningEvent.Kind.EXERCISE_TYPES_CHANGED), kinds(events));
    }

    @Test
    void removedObserver_hearsNothingMore() throws Exception {
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        Observer observer = new Observer() {
            @Override
            public void update(LearningEventSource source) {
                events.add(source.getLastEvent());
            }
        };
        facade.addObserver(observer);
        facade.removeObserver(observer);

        facade.createChapter("درس");

        assertTrue(events.isEmpty());
    }

    /** Registers a hand-written observer and returns the list it fills. */
    private List<LearningEvent> observe() {
        final List<LearningEvent> events = new ArrayList<LearningEvent>();
        facade.addObserver(new Observer() {
            @Override
            public void update(LearningEventSource source) {
                events.add(source.getLastEvent());
            }
        });
        return events;
    }

    private static List<LearningEvent.Kind> kinds(List<LearningEvent> events) {
        List<LearningEvent.Kind> kinds = new ArrayList<LearningEvent.Kind>();
        for (LearningEvent event : events) {
            kinds.add(event.getKind());
        }
        return kinds;
    }
}
