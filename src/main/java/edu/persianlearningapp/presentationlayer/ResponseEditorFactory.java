package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.PersianTypingQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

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

    /** Builds the editor for one question of a known type. */
    interface Creator {
        ResponseEditor create(QuestionDTO question);
    }

    private final Map<ExerciseType, Creator> creators = new EnumMap<ExerciseType, Creator>(ExerciseType.class);

    ResponseEditorFactory() {
        creators.put(ExerciseType.MULTIPLE_CHOICE,
                q -> new ChoiceResponseEditor((MultipleChoiceQuestionDTO) q));
        creators.put(ExerciseType.VOCABULARY_MATCHING,
                q -> new MatchingResponseEditor((VocabularyMatchingQuestionDTO) q));
        creators.put(ExerciseType.SENTENCE_COMPLETION,
                q -> new TextResponseEditor(q.getId(), ((SentenceCompletionQuestionDTO) q).getSentence(),
                        "خالی جگہ کے لیے لفظ لکھیں — Type the missing word(s)", 1));
        creators.put(ExerciseType.TRANSLATION,
                q -> new TextResponseEditor(q.getId(), ((TranslationQuestionDTO) q).getSourceText(),
                        "آپ کا ترجمہ — Your translation", 3));
        creators.put(ExerciseType.PERSIAN_TYPING,
                q -> new TextResponseEditor(((PersianTypingQuestionDTO) q).getId(), null,
                        "فارسی میں لکھیں — Type your answer in Persian", 2));
    }

    ResponseEditor create(QuestionDTO question) {
        Creator creator = creators.get(question.getExerciseType());
        if (creator == null) {
            throw new IllegalArgumentException("No answer area for " + question.getExerciseType());
        }
        return creator.create(question);
    }
}
