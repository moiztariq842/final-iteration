package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.businesslayer.BusinessException.Kind;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChoiceResponseDTO;
import edu.persianlearningapp.dto.ExercisePresentationDTO;
import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ExerciseSubmissionDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MatchingResponseDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.ResponseDTO;
import edu.persianlearningapp.dto.TextResponseDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Business Object for UC-11 on the server - Iteration 4 (WP-02, Wabil Rehman): STATELESS.
 *
 * It replaces the Iteration 3 ExerciseAttemptBO, which kept ONE attempt inside the shared facade (fine for
 * one desktop user, wrong for four clients on one server). Now:
 *   - startExercise  : loads the chapter's configured questions in their saved order (FR-EA-01, FR-EA-02, BR-06)
 *                      and returns them WITHOUT correct answers (QuestionViewMapper);
 *   - submitExercise : checks the whole submission, loads the REAL questions again from the database and
 *                      evaluates them with the same ExerciseEvaluator (Strategy pattern) as Iteration 3, so a
 *                      remote attempt gets exactly the same score as a local one.
 * Nothing is kept between the two calls and nothing is written (BR-12), so any number of learners can
 * use it at the same time. The attempt itself (State pattern) now lives in the client.
 */
public class ExerciseEvaluationBO implements IExerciseEvaluationBO {

    private final IDALFacade dal;
    private final ExerciseQuestionLoader exerciseQuestions;
    private final ExerciseEvaluator evaluator;
    private final QuestionViewMapper views = new QuestionViewMapper();

    /** The evaluator is injected, so tests can give it their own scoring rules (DIP). */
    public ExerciseEvaluationBO(IDALFacade dal, ExerciseEvaluator evaluator) {
        if (dal == null || evaluator == null) {
            throw new IllegalArgumentException("DAL facade and evaluator are required.");
        }
        this.dal = dal;
        this.exerciseQuestions = new ExerciseQuestionLoader(dal);
        this.evaluator = evaluator;
    }

    @Override
    public ExercisePresentationDTO startExercise(String chapterId) throws BusinessException {
        ChapterDTO chapter = existingChapter(chapterId);
        List<QuestionDTO> questions = load(chapter.getId());
        if (questions.isEmpty()) {                                                           // BR-06
            throw new BusinessException("exercise",
                    "اس باب میں ابھی کوئی مشق نہیں ہے۔ (This chapter has no exercise questions yet.)");
        }
        return new ExercisePresentationDTO(chapter.getId(), chapter.getTitle(), views.toViews(questions));
    }

    @Override
    public ExerciseResultDTO submitExercise(ExerciseSubmissionDTO submission) throws BusinessException {
        if (submission == null || submission.getQuestionIds().isEmpty()) {
            throw invalid("The submission has no questions.");
        }
        ChapterDTO chapter = existingChapter(submission.getChapterId());

        // the questions as they are in the database NOW - never the client's copy
        Map<String, QuestionDTO> chapterQuestions = new LinkedHashMap<String, QuestionDTO>();
        for (QuestionDTO question : load(chapter.getId())) {
            chapterQuestions.put(question.getId(), question);
        }

        // the shown questions, in the shown order: each must belong to this chapter's exercise, once (BR-07)
        List<QuestionDTO> shown = new ArrayList<QuestionDTO>();
        Set<String> seen = new HashSet<String>();
        for (String questionId : submission.getQuestionIds()) {
            if (!seen.add(questionId)) {
                throw invalid("Question " + questionId + " appears twice in the submission.");
            }
            QuestionDTO question = chapterQuestions.get(questionId);
            if (question == null) {
                throw new BusinessException("exercise",
                        "یہ مشق شروع ہونے کے بعد سرور پر بدل گئی ہے۔ براہ کرم مشق دوبارہ شروع کریں۔\n"
                        + "(This exercise was changed on the server after you started it - question " + questionId
                        + " is not part of it any more. Please start the exercise again.)", Kind.CONFLICT, null);
            }
            shown.add(question);
        }

        // at most one response per shown question, of the right kind, using only the question's own ids
        Map<String, ResponseDTO> responses = new LinkedHashMap<String, ResponseDTO>();
        for (ResponseDTO response : submission.getResponses()) {
            if (response == null || response.getQuestionId() == null) {
                throw invalid("A response without a question was sent.");
            }
            QuestionDTO question = seen.contains(response.getQuestionId())
                    ? chapterQuestions.get(response.getQuestionId()) : null;
            if (question == null) {
                throw invalid("A response was sent for question " + response.getQuestionId()
                        + ", which is not one of the submitted questions.");
            }
            if (responses.put(question.getId(), response) != null) {
                throw invalid("Question " + question.getId() + " has two responses.");
            }
            checkResponseFits(question, response);
        }
        return evaluator.evaluate(chapter.getId(), chapter.getTitle(), shown, responses);
    }

    // ---------------------------------------------------------------- helpers

    private ChapterDTO existingChapter(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter", "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        try {
            ChapterDTO chapter = dal.getChapterById(chapterId);
            if (chapter == null) {
                throw new BusinessException("chapter",
                        "یہ باب اب موجود نہیں ہے۔ (This chapter no longer exists.)");
            }
            return chapter;
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the exercise", e);
        }
    }

    private List<QuestionDTO> load(String chapterId) throws BusinessException {
        try {
            return exerciseQuestions.loadConfiguredQuestions(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the exercise", e);
        }
    }

    /** The response must be the kind of answer the question asks for and may only name the question's own items. */
    private static void checkResponseFits(QuestionDTO question, ResponseDTO response) throws BusinessException {
        switch (question.getExerciseType()) {
            case MULTIPLE_CHOICE:
                if (!(response instanceof ChoiceResponseDTO)) {
                    throw wrongKind(question);
                }
                String optionId = ((ChoiceResponseDTO) response).getSelectedOptionId();
                if (response.isAnswered() && !hasOption((MultipleChoiceQuestionDTO) question, optionId)) {
                    throw invalid("Option " + optionId + " does not belong to question " + question.getId() + ".");
                }
                break;
            case VOCABULARY_MATCHING:
                if (!(response instanceof MatchingResponseDTO)) {
                    throw wrongKind(question);
                }
                checkPairs((VocabularyMatchingQuestionDTO) question, ((MatchingResponseDTO) response).getChosenPairs());
                break;
            default:                                                    // sentence completion, translation, typing
                if (!(response instanceof TextResponseDTO)) {
                    throw wrongKind(question);
                }
        }
    }

    private static boolean hasOption(MultipleChoiceQuestionDTO question, String optionId) {
        for (AnswerOptionDTO option : question.getOptions()) {
            if (option.getId().equals(optionId)) {
                return true;
            }
        }
        return false;
    }

    private static void checkPairs(VocabularyMatchingQuestionDTO question, Map<String, String> chosen)
            throws BusinessException {
        Set<String> left = new HashSet<String>();
        Set<String> right = new HashSet<String>();
        for (MatchingPairDTO pair : question.getPairs()) {
            left.add(pair.getLeftItem());
            right.add(pair.getRightItem());
        }
        for (Map.Entry<String, String> pair : chosen.entrySet()) {
            if (!left.contains(pair.getKey()) || !right.contains(pair.getValue())) {
                throw invalid("A matched pair names a word that is not in question " + question.getId() + ".");
            }
        }
    }

    private static BusinessException wrongKind(QuestionDTO question) {
        return invalid("The answer to question " + question.getId() + " is not a "
                + question.getExerciseType().name().toLowerCase().replace('_', ' ') + " answer.");
    }

    private static BusinessException invalid(String englishReason) {
        return new BusinessException("submission",
                "جمع کرائے گئے جوابات درست نہیں، اس لیے ان کی جانچ نہیں کی گئی۔\n"
                + "(The submitted answers were not accepted, so nothing was evaluated: " + englishReason + ")",
                Kind.VALIDATION, null);
    }
}
