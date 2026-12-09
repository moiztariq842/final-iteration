package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dataaccesslayer.StubDAOFactory;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Iteration 3 common - the exercise of a chapter: only configured types (FR-EA-01), in the saved
 * order (FR-EA-02), only the chapter's own questions (BR-07), with all their data.
 */
class ExerciseQuestionLoaderTest {

    private static final String CHAPTER = "ch-1";
    private static final String OTHER = "ch-2";

    private IDALFacade dal;
    private ExerciseQuestionLoader loader;

    @BeforeEach
    void setUp() throws Exception {
        dal = new StubDAOFactory().createDALFacade();
        loader = new ExerciseQuestionLoader(dal);
        dal.addChapter(new ChapterDTO(CHAPTER, "Greetings"));
        dal.addChapter(new ChapterDTO(OTHER, "Numbers"));
    }

    private void addChoice(String id, String chapter, int order) throws Exception {
        dal.addMultipleChoiceQuestion(new MultipleChoiceQuestionDTO(id, chapter, order, "prompt " + id,
                Arrays.asList(new AnswerOptionDTO("o1", "a", true), new AnswerOptionDTO("o2", "b", false))));
    }

    private void addTranslation(String id, String chapter, int order) throws Exception {
        dal.addTranslationQuestion(new TranslationQuestionDTO(id, chapter, order, "prompt " + id, "سلام", "سلام", null));
    }

    @Test
    void questions_comeInTheSavedOrderAcrossTypes() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Arrays.asList(ExerciseType.MULTIPLE_CHOICE, ExerciseType.TRANSLATION));
        addTranslation("t1", CHAPTER, 1);
        addChoice("m1", CHAPTER, 2);
        addTranslation("t2", CHAPTER, 3);

        assertEquals(Arrays.asList("t1", "m1", "t2"), ids(loader.loadConfiguredQuestions(CHAPTER)));
    }

    @Test
    void onlyTheChaptersConfiguredTypes_areIncluded() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        addChoice("m1", CHAPTER, 1);
        addTranslation("t1", CHAPTER, 2);           // translation is not configured for this chapter

        assertEquals(Collections.singletonList("m1"), ids(loader.loadConfiguredQuestions(CHAPTER)));
    }

    @Test
    void questionsOfOtherChapters_areNeverIncluded() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        dal.saveExerciseTypes(OTHER, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        addChoice("m1", CHAPTER, 1);
        addChoice("m2", OTHER, 1);

        assertEquals(Collections.singletonList("m1"), ids(loader.loadConfiguredQuestions(CHAPTER)));
    }

    @Test
    void loadedQuestions_carryTheirFullData() throws Exception {
        dal.saveExerciseTypes(CHAPTER, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        addChoice("m1", CHAPTER, 1);

        QuestionDTO loaded = loader.loadConfiguredQuestions(CHAPTER).get(0);
        assertTrue(loaded instanceof MultipleChoiceQuestionDTO);
        assertEquals(2, ((MultipleChoiceQuestionDTO) loaded).getOptions().size());
    }

    @Test
    void chapterWithoutConfiguredTypes_hasNoExercise() throws Exception {
        addChoice("m1", CHAPTER, 1);
        assertTrue(loader.loadConfiguredQuestions(CHAPTER).isEmpty());
    }

    private static List<String> ids(List<QuestionDTO> questions) {
        List<String> ids = new ArrayList<String>();
        for (QuestionDTO question : questions) {
            ids.add(question.getId());
        }
        return ids;
    }
}
