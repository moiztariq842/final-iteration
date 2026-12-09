package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dto.ComponentContentDTO;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;

import java.util.ArrayList;
import java.util.List;

/**
 * Business Object for UC-03: Manage chapter instructional content.
 *
 * The administrator writes Persian / Urdu text inside each configured component.
 * Text is saved exactly as typed (never trimmed) so no character is lost (FR-CS-07).
 * Invalid text is rejected before saving, so the last valid content stays (BR-06).
 */
public class ContentBO implements IContentBO {

    private final IDALFacade dal;

    public ContentBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** UC-03 step 1: the configured components of a chapter in their selected order. */
    @Override
    public List<ChapterComponentDTO> getComponentsForEditing(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter",
                    "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        try {
            if (dal.getChapterById(chapterId) == null) {
                throw new BusinessException("chapter",
                        "یہ باب موجود نہیں ہے۔ (This chapter does not exist.)");
            }
            return dal.getComponentsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the chapter components", e);
        }
    }

    /** FR-CS-04 (view): the text of a component, or "" if nothing has been written yet. */
    @Override
    public String getComponentContent(String componentId) throws BusinessException {
        requireComponent(componentId);
        try {
            ComponentContentDTO content = dal.getContent(componentId);
            return content == null ? "" : content.getText();
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the content", e);
        }
    }

    /** FR-CS-04 (add / edit): validates and saves the text of a component. */
    @Override
    public void saveComponentContent(String componentId, String text) throws BusinessException {
        requireComponent(componentId);
        validateText(text);
        try {
            dal.saveContent(new ComponentContentDTO(componentId, text));
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the content", e);
        }
    }

    /** FR-CS-04 (remove): clears the text of a component (the component stays in the structure). */
    @Override
    public void removeComponentContent(String componentId) throws BusinessException {
        requireComponent(componentId);
        try {
            dal.deleteContent(componentId);
        } catch (DALException e) {
            throw BusinessException.databaseError("removing the content", e);
        }
    }

    /** BR-02: the components of a chapter that still have no content. */
    @Override
    public List<ChapterComponentDTO> getIncompleteComponents(String chapterId) throws BusinessException {
        List<ChapterComponentDTO> missing = new ArrayList<ChapterComponentDTO>();
        for (ChapterComponentDTO component : getComponentsForEditing(chapterId)) {
            if (getComponentContent(component.getId()).trim().isEmpty()) {
                missing.add(component);
            }
        }
        return missing;
    }

    /** BR-02: a chapter is complete when it has components and every one has content. */
    @Override
    public boolean isChapterComplete(String chapterId) throws BusinessException {
        return !getComponentsForEditing(chapterId).isEmpty()
                && getIncompleteComponents(chapterId).isEmpty();
    }

    private void validateText(String text) throws BusinessException {
        if (text == null || text.trim().isEmpty()) {
            throw new BusinessException("content",
                    "مواد خالی ہے۔ براہ کرم اس حصے کا فارسی یا اردو متن درج کریں۔\n"
                    + "(Content is empty. Please enter the Persian or Urdu text for this component.)");
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean normalWhitespace = ch == '\n' || ch == '\r' || ch == '\t';
            if (Character.getType(ch) == Character.CONTROL && !normalWhitespace) {
                throw new BusinessException("content",
                        "مواد میں ایک پوشیدہ کنٹرول حرف ہے (مقام " + (i + 1) + ")۔ اسے ہٹا دیں۔\n"
                        + "(Content contains a hidden control character at position " + (i + 1)
                        + ". Please remove it.)");
            }
        }
    }

    private ChapterComponentDTO requireComponent(String componentId) throws BusinessException {
        if (componentId == null || componentId.trim().isEmpty()) {
            throw new BusinessException("component",
                    "براہ کرم پہلے ایک حصہ منتخب کریں۔ (Please select a component first.)");
        }
        ChapterComponentDTO component;
        try {
            component = dal.getComponentById(componentId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the component", e);
        }
        if (component == null) {
            throw new BusinessException("component",
                    "یہ حصہ موجود نہیں ہے۔ (This component does not exist.)");
        }
        return component;
    }
}
