package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static edu.persianlearningapp.dataaccesslayer.ExerciseType.MULTIPLE_CHOICE;
import static edu.persianlearningapp.dataaccesslayer.ExerciseType.SENTENCE_COMPLETION;
import static edu.persianlearningapp.dataaccesslayer.ExerciseType.TRANSLATION;
import static edu.persianlearningapp.dataaccesslayer.ExerciseType.VOCABULARY_MATCHING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercise configuration of a chapter (FR-EX-01 to FR-EX-04) - shared by UC-05 to UC-08.
 */
class ExerciseConfigurationBOTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER_CHAPTER = "ch-2";

    private StubDAOFactory stubs;
    private IDALFacade dal;
    private ExerciseConfigurationBO configurationBO;

    @BeforeEach
    void setUp() throws Exception {
        stubs = new StubDAOFactory();
        dal = stubs.createDALFacade();
        configurationBO = new ExerciseConfigurationBO(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Greetings"));
        dal.addChapter(new ChapterDTO(OTHER_CHAPTER, "Numbers"));
    }

    @Test
    void supportedTypes_areTheFourIteration2TypesAndPersianTyping() {
        assertEquals(Arrays.asList(MULTIPLE_CHOICE, VOCABULARY_MATCHING, SENTENCE_COMPLETION, TRANSLATION,
                ExerciseType.PERSIAN_TYPING), configurationBO.getSupportedExerciseTypes());
    }

    @Test
    void newChapter_usesNoExerciseTypes() throws Exception {
        assertTrue(configurationBO.getChapterExerciseTypes(CHAPTER).isEmpty());
    }

    @Test
    void saveExerciseTypes_anySubset_isSavedInStandardOrder() throws Exception {
        List<ExerciseType> saved = configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(TRANSLATION, MULTIPLE_CHOICE));

        assertEquals(Arrays.asList(MULTIPLE_CHOICE, TRANSLATION), saved);
        assertEquals(Arrays.asList(MULTIPLE_CHOICE, TRANSLATION), configurationBO.getChapterExerciseTypes(CHAPTER));
    }

    @Test
    void saveExerciseTypes_allFiveTypes_isAllowed() throws Exception {
        configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.values()));

        assertEquals(5, configurationBO.getChapterExerciseTypes(CHAPTER).size());
    }

    @Test
    void saveExerciseTypes_emptySelection_isAllowed() throws Exception {
        configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(SENTENCE_COMPLETION));

        configurationBO.saveChapterExerciseTypes(CHAPTER, Collections.<ExerciseType>emptyList());

        assertTrue(configurationBO.getChapterExerciseTypes(CHAPTER).isEmpty());
    }

    @Test
    void differentChapters_haveIndependentSelections() throws Exception {
        configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(VOCABULARY_MATCHING));
        configurationBO.saveChapterExerciseTypes(OTHER_CHAPTER, Arrays.asList(TRANSLATION, SENTENCE_COMPLETION));

        assertEquals(Arrays.asList(VOCABULARY_MATCHING), configurationBO.getChapterExerciseTypes(CHAPTER));
        assertEquals(Arrays.asList(SENTENCE_COMPLETION, TRANSLATION), configurationBO.getChapterExerciseTypes(OTHER_CHAPTER));
    }

    @Test
    void saveExerciseTypes_unknownChapter_isRejected() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> configurationBO.saveChapterExerciseTypes("missing", Arrays.asList(TRANSLATION)));
        assertEquals("chapter", e.getField());
    }

    @Test
    void saveExerciseTypes_duplicateType_isRejectedAndOldSelectionKept() throws Exception {
        configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(MULTIPLE_CHOICE));

        BusinessException e = assertThrows(BusinessException.class,
                () -> configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(TRANSLATION, TRANSLATION)));

        assertEquals("exerciseType", e.getField());
        assertEquals(Arrays.asList(MULTIPLE_CHOICE), configurationBO.getChapterExerciseTypes(CHAPTER));
    }

    @Test
    void saveExerciseTypes_nullListOrNullType_isRejected() {
        assertThrows(BusinessException.class, () -> configurationBO.saveChapterExerciseTypes(CHAPTER, null));
        assertThrows(BusinessException.class,
                () -> configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(TRANSLATION, null)));
    }

    @Test
    void removingTypeThatHasQuestions_isRejectedUntilItsQuestionsAreDeleted() throws Exception {
        configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(MULTIPLE_CHOICE, TRANSLATION));
        // a multiple-choice question, put straight into the stub store (only common data is needed)
        stubs.questionDAO.rows.put("q1", new QuestionDTO("q1", CHAPTER, MULTIPLE_CHOICE, 1, "سلام یعنی چه؟"));

        BusinessException e = assertThrows(BusinessException.class,
                () -> configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(TRANSLATION)));
        assertEquals("exerciseType", e.getField());
        assertEquals(Arrays.asList(MULTIPLE_CHOICE, TRANSLATION), configurationBO.getChapterExerciseTypes(CHAPTER));

        stubs.questionDAO.rows.remove("q1");
        configurationBO.saveChapterExerciseTypes(CHAPTER, Arrays.asList(TRANSLATION));

        assertEquals(Arrays.asList(TRANSLATION), configurationBO.getChapterExerciseTypes(CHAPTER));
    }
}
