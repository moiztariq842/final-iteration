package edu.persianlearningapp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everything the learner needs to read one chapter (UC-10): its title, its sections in the
 * administrator-defined order (FR-LC-03), its glossary (FR-LC-05) and how many exercise
 * questions are configured, so the screen knows whether the exercise can start (FR-LC-06, BR-06).
 */
public class ChapterReadingDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final String chapterId;
    private final String title;
    private final List<ReadingSectionDTO> sections;
    private final List<GlossaryEntryDTO> glossary;
    private final int exerciseQuestionCount;

    public ChapterReadingDTO(String chapterId, String title, List<ReadingSectionDTO> sections,
                             List<GlossaryEntryDTO> glossary, int exerciseQuestionCount) {
        this.chapterId = chapterId;
        this.title = title;
        this.sections = Collections.unmodifiableList(
                sections == null ? new ArrayList<ReadingSectionDTO>() : new ArrayList<ReadingSectionDTO>(sections));
        this.glossary = Collections.unmodifiableList(
                glossary == null ? new ArrayList<GlossaryEntryDTO>() : new ArrayList<GlossaryEntryDTO>(glossary));
        this.exerciseQuestionCount = exerciseQuestionCount;
    }

    public String getChapterId() {
        return chapterId;
    }

    public String getTitle() {
        return title;
    }

    public List<ReadingSectionDTO> getSections() {
        return sections;
    }

    public List<GlossaryEntryDTO> getGlossary() {
        return glossary;
    }

    public int getExerciseQuestionCount() {
        return exerciseQuestionCount;
    }

    /** BR-06: the exercise can only begin when at least one question is configured. */
    public boolean hasExercise() {
        return exerciseQuestionCount > 0;
    }
}
