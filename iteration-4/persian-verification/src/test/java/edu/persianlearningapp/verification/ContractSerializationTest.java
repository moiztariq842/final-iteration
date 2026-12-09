package edu.persianlearningapp.verification;

import edu.persianlearningapp.contract.ContractInfo;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChoiceOptionViewDTO;
import edu.persianlearningapp.dto.ExercisePresentationDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseSubmissionDTO;
import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.QuestionResultDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.ServerStatusDTO;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** WP-01 contract checks: DTOs serialize without loss, and presentation DTOs hide answers (AR-RC-04, AR-RC-06). */
class ContractSerializationTest {

    private static final String PERSIAN = "سلام دنیا";
    private static final String URDU = "آپ کیسے ہیں";

    /** Every concrete DTO class that crosses the RMI boundary (enums and the Versioned interface excluded). */
    private static final List<String> TRANSFERRED_DTOS = Arrays.asList(
            "AnswerOptionDTO", "ChapterComponentDTO", "ChapterDTO", "ChapterReadingDTO", "ChoiceOptionViewDTO",
            "ChoiceResponseDTO", "ComponentContentDTO", "ExercisePresentationDTO", "ExerciseQuestionViewDTO",
            "ExerciseResultDTO", "ExerciseSubmissionDTO", "FeedbackItemDTO", "FeedbackRowDTO", "GlossaryEntryDTO",
            "MatchingPairDTO", "MatchingResponseDTO", "MultipleChoiceQuestionDTO", "PersianTypingQuestionDTO",
            "QuestionDTO", "QuestionResultDTO", "ReadingSectionDTO", "ResponseDTO", "ResultFeedbackDTO",
            "SentenceCompletionQuestionDTO", "ServerStatusDTO", "TextResponseDTO", "TranslationQuestionDTO",
            "VocabularyMatchingQuestionDTO");

    /** Field or type names that would reveal an answer key in a learner-facing DTO. */
    private static final Pattern ANSWER_NAMES =
            Pattern.compile("(?i).*(correct|answer|alternative|model|expected).*");

    @SuppressWarnings("unchecked")
    static <T> T roundTrip(T value) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(value);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (T) in.readObject();
        }
    }

    @Test
    void serverStatusSurvivesRoundTrip() throws Exception {
        ServerStatusDTO copy = roundTrip(new ServerStatusDTO(ContractInfo.VERSION, 7L, 123456L));
        assertEquals(ContractInfo.VERSION, copy.getContractVersion());
        assertEquals(7L, copy.getDataRevision());
        assertEquals(123456L, copy.getServerStartedAt());
    }

    @Test
    void persianAndUrduTextSurvivesRoundTrip() throws Exception {
        ChapterDTO copy = roundTrip(new ChapterDTO("ch-1", PERSIAN + " / " + URDU));
        assertEquals("ch-1", copy.getId());
        assertEquals(PERSIAN + " / " + URDU, copy.getTitle());
    }

    @Test
    void presentationDtoKeepsPromptsAndOptionsButNoAnswerFlags() throws Exception {
        ExercisePresentationDTO presentation = new ExercisePresentationDTO("ch-1", "باب ۱", Arrays.asList(
                new ExerciseQuestionViewDTO("q-1", ExerciseType.MULTIPLE_CHOICE, "معنی؟", null,
                        Arrays.asList(new ChoiceOptionViewDTO("o-1", PERSIAN), new ChoiceOptionViewDTO("o-2", URDU)),
                        new ArrayList<String>(), new ArrayList<String>())));

        ExercisePresentationDTO copy = roundTrip(presentation);
        assertEquals("باب ۱", copy.getChapterTitle());
        assertEquals(1, copy.getQuestions().size());
        ExerciseQuestionViewDTO question = copy.getQuestions().get(0);
        assertEquals("معنی؟", question.getPrompt());
        assertEquals(PERSIAN, question.getOptions().get(0).getText());
        assertEquals(URDU, question.getOptions().get(1).getText());
    }

    @Test
    void submissionAndResultDtosRoundTrip() throws Exception {
        ExerciseSubmissionDTO submission = roundTrip(new ExerciseSubmissionDTO("ch-1",
                Arrays.asList("q-1", "q-2"), new ArrayList<ResponseDTO>()));
        assertEquals("ch-1", submission.getChapterId());
        assertEquals(Arrays.asList("q-1", "q-2"), submission.getQuestionIds());

        ExerciseResultDTO result = roundTrip(new ExerciseResultDTO("ch-1", "باب", 0.75,
                new ArrayList<QuestionResultDTO>()));
        assertEquals(0.75, result.getOverallScore(), 0.0);
        assertNotNull(result.getQuestionResults());
    }

    @Test
    void everyTransferredDtoIsSerializableWithExplicitVersion() throws Exception {
        for (String simpleName : TRANSFERRED_DTOS) {
            Class<?> dto = Class.forName("edu.persianlearningapp.dto." + simpleName);
            assertTrue(Serializable.class.isAssignableFrom(dto), simpleName + " must implement Serializable");
            Field uid = dto.getDeclaredField("serialVersionUID");
            assertTrue(Modifier.isStatic(uid.getModifiers()) && Modifier.isFinal(uid.getModifiers()),
                    simpleName + " must declare a static final serialVersionUID");
        }
    }

    @Test
    void presentationDtoGraphContainsNoAnswerFields() throws Exception {
        List<Class<?>> graph = Arrays.<Class<?>>asList(
                ExercisePresentationDTO.class, ExerciseQuestionViewDTO.class, ChoiceOptionViewDTO.class);
        for (Class<?> type : graph) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                assertFalse(ANSWER_NAMES.matcher(field.getName()).matches(),
                        type.getSimpleName() + "." + field.getName() + " would expose an answer");
            }
        }
    }

    @Test
    void contractDefaultsAreTheDocumentedOnes() {
        assertFalse(ContractInfo.VERSION.trim().isEmpty());
        assertEquals(1099, ContractInfo.DEFAULT_REGISTRY_PORT);
        assertEquals(1100, ContractInfo.DEFAULT_SERVICE_PORT);
        assertEquals("PersianLearningService", ContractInfo.DEFAULT_SERVICE_NAME);
    }
}
