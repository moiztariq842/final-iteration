package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterReadingDTO;

import java.util.List;

/**
 * Business operations of UC-10: browse, select and read a chapter (learner).
 * Small interface (Interface Segregation Principle): the learner's chapter screens depend only on
 * this, never on the administrator's operations.
 */
public interface ILearnerChapterBO {

    /** FR-LC-01: the chapters a learner can open (an empty list when none exist, FR-LC-07). */
    List<ChapterDTO> getAvailableChapters() throws BusinessException;

    /** FR-LC-02 to FR-LC-05: the chapter's sections in their configured order and its glossary. */
    ChapterReadingDTO openChapter(String chapterId) throws BusinessException;
}
