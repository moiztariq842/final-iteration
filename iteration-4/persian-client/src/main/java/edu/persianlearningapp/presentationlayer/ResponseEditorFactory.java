package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ExerciseType;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;

import java.util.EnumMap;
import java.util.Map;

/**
 * FACTORY - creates the right answer area for each question type (UC-11, FR-EA-03 to FR-EA-05).
 *
 * The problem it solves: the exercise screen shows five kinds of question in any mix. Instead of
 * the screen deciding with if/else which Swing components to build, it asks this factory for a
 * ResponseEditor; each type has one small creator registered here. A new question type needs one
 * new editor class and one line in this factory - the exercise screen does not change (Open/Closed).
 */
class ResponseEditorFactory {

    // Iteration 4: every editor is built from the learner's view of the question (ExerciseQuestionViewDTO),
    // which has no correct answers - the answer key stays on the server.

    /** Builds the editor for one question of a known type. */
    interface Creator {
        ResponseEditor create(ExerciseQuestionViewDTO question);
    }

    private final Map<ExerciseType, Creator> creators = new EnumMap<ExerciseType, Creator>(ExerciseType.class);

    ResponseEditorFactory() {
        creators.put(ExerciseType.MULTIPLE_CHOICE, q -> new ChoiceResponseEditor(q));
        creators.put(ExerciseType.VOCABULARY_MATCHING, q -> new MatchingResponseEditor(q));
        creators.put(ExerciseType.SENTENCE_COMPLETION,
                q -> new TextResponseEditor(q.getId(), q.getBodyText(),
                        "خالی جگہ کے لیے لفظ لکھیں — Type the missing word(s)", 1));
        creators.put(ExerciseType.TRANSLATION,
                q -> new TextResponseEditor(q.getId(), q.getBodyText(),
                        "آپ کا ترجمہ — Your translation", 3));
        creators.put(ExerciseType.PERSIAN_TYPING,
                q -> new TextResponseEditor(q.getId(), null,
                        "فارسی میں لکھیں — Type your answer in Persian", 2));
    }

    ResponseEditor create(ExerciseQuestionViewDTO question) {
        Creator creator = creators.get(question.getExerciseType());
        if (creator == null) {
            throw new IllegalArgumentException("No answer area for " + question.getExerciseType());
        }
        return creator.create(question);
    }
}
