package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.AnswerOptionDTO;
import edu.persianlearningapp.dto.ChoiceOptionViewDTO;
import edu.persianlearningapp.dto.ExerciseQuestionViewDTO;
import edu.persianlearningapp.dto.MatchingPairDTO;
import edu.persianlearningapp.dto.MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dto.QuestionDTO;
import edu.persianlearningapp.dto.SentenceCompletionQuestionDTO;
import edu.persianlearningapp.dto.TranslationQuestionDTO;
import edu.persianlearningapp.dto.VocabularyMatchingQuestionDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Iteration 4 (WP-02, Wabil Rehman): turns a full question (with its answer key) into the learner's view of
 * it (ExerciseQuestionViewDTO) - the only form of a question that is sent to a learner's client.
 *
 * What is LEFT OUT on purpose: the "correct" flag of every option, the model answer and every alternative
 * answer, and which right item belongs to which left word (the right items are sorted, as the Iteration 3
 * answer area already did, so their order says nothing).
 */
class QuestionViewMapper {

    List<ExerciseQuestionViewDTO> toViews(List<QuestionDTO> questions) {
        List<ExerciseQuestionViewDTO> views = new ArrayList<ExerciseQuestionViewDTO>();
        for (QuestionDTO question : questions) {
            views.add(toView(question));
        }
        return views;
    }

    ExerciseQuestionViewDTO toView(QuestionDTO question) {
        List<ChoiceOptionViewDTO> options = new ArrayList<ChoiceOptionViewDTO>();
        List<String> leftItems = new ArrayList<String>();
        List<String> rightItems = new ArrayList<String>();
        String bodyText = null;
        if (question instanceof MultipleChoiceQuestionDTO) {
            for (AnswerOptionDTO option : ((MultipleChoiceQuestionDTO) question).getOptions()) {
                options.add(new ChoiceOptionViewDTO(option.getId(), option.getText()));   // no "correct" flag
            }
        } else if (question instanceof VocabularyMatchingQuestionDTO) {
            for (MatchingPairDTO pair : ((VocabularyMatchingQuestionDTO) question).getPairs()) {
                leftItems.add(pair.getLeftItem());
                rightItems.add(pair.getRightItem());
            }
            Collections.sort(rightItems);                                                 // pairing not given away
        } else if (question instanceof SentenceCompletionQuestionDTO) {
            bodyText = ((SentenceCompletionQuestionDTO) question).getSentence();          // the blank, not the answer
        } else if (question instanceof TranslationQuestionDTO) {
            bodyText = ((TranslationQuestionDTO) question).getSourceText();
        }
        return new ExerciseQuestionViewDTO(question.getId(), question.getExerciseType(), question.getPrompt(),
                bodyText, options, leftItems, rightItems);
    }
}
