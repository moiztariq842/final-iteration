package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterReadingDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dto.GlossaryEntryDTO;
import edu.persianlearningapp.dto.ReadingSectionDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Business Object for UC-10: Browse, select and read a chapter.
 *
 * It only READS the material prepared in Iterations 1 and 2 (SRS 7.1) - it never changes or copies
 * it. A chapter is shown in the administrator-defined component order (FR-LC-03); a component the
 * administrator has not filled in yet is left out, so the learner never sees an empty section;
 * the glossary component is always shown, as the chapter glossary (FR-LC-05). The number of
 * configured exercise questions tells the screen whether "Start exercise" is possible (BR-06).
 */
public class LearnerChapterBO implements ILearnerChapterBO {

    private final IDALFacade dal;
    private final ExerciseQuestionLoader exerciseQuestions;

    public LearnerChapterBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
        this.exerciseQuestions = new ExerciseQuestionLoader(dal);
    }

    @Override
    public List<ChapterDTO> getAvailableChapters() throws BusinessException {
        try {
            return dal.getAllChapters();
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the chapters", e);
        }
    }

    @Override
    public ChapterReadingDTO openChapter(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter",
                    "براہ کرم ایک باب منتخب کریں۔ (Please select a chapter.)");
        }
        try {
            ChapterDTO chapter = dal.getChapterById(chapterId);
            if (chapter == null) {
                throw new BusinessException("chapter",
                        "یہ باب اب موجود نہیں ہے۔ براہ کرم فہرست سے دوسرا باب منتخب کریں۔\n"
                        + "(This chapter no longer exists. Please choose another chapter from the list.)");
            }
            return new ChapterReadingDTO(chapter.getId(), chapter.getTitle(), readSections(chapterId),
                    dal.getGlossaryEntriesByChapter(chapterId),
                    exerciseQuestions.loadConfiguredQuestions(chapterId).size());
        } catch (DALException e) {
            throw BusinessException.databaseError("opening the chapter", e);
        }
    }

    /** FR-LC-03: the components in their saved position, each with its saved text. */
    private List<ReadingSectionDTO> readSections(String chapterId) throws DALException {
        List<ChapterComponentDTO> components = new ArrayList<ChapterComponentDTO>(dal.getComponentsByChapter(chapterId));
        Collections.sort(components, new Comparator<ChapterComponentDTO>() {
            @Override
            public int compare(ChapterComponentDTO a, ChapterComponentDTO b) {
                return Integer.compare(a.getPosition(), b.getPosition());
            }
        });
        List<ReadingSectionDTO> sections = new ArrayList<ReadingSectionDTO>();
        for (ChapterComponentDTO component : components) {
            ComponentContentDTO content = dal.getContent(component.getId());
            String text = content == null ? null : content.getText();
            boolean glossary = component.getType() == ComponentType.GLOSSARY;
            if (glossary || (text != null && !text.trim().isEmpty())) {
                sections.add(new ReadingSectionDTO(component.getType(), component.getPosition(), text));
            }
        }
        return sections;
    }
}
