package edu.persianlearningapp.dto;

import edu.persianlearningapp.dataaccesslayer.ComponentType;

/**
 * DTO for one component selected in a chapter's structure (UC-02).
 * It stores WHICH component is used and at WHICH position.
 * The text inside the component is kept separately in {@link ComponentContentDTO} (UC-03),
 * so re-ordering the structure never touches the saved content.
 */
public class ChapterComponentDTO {

    private String id;
    private String chapterId;
    private ComponentType type;
    private int position;   // 1 = first component in the chapter

    public ChapterComponentDTO() {
    }

    public ChapterComponentDTO(String id, String chapterId, ComponentType type, int position) {
        this.id = id;
        this.chapterId = chapterId;
        this.type = type;
        this.position = position;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getChapterId() {
        return chapterId;
    }

    public void setChapterId(String chapterId) {
        this.chapterId = chapterId;
    }

    public ComponentType getType() {
        return type;
    }

    public void setType(ComponentType type) {
        this.type = type;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    @Override
    public String toString() {
        return position + ". " + (type == null ? "" : type.getDisplayLabel());
    }
}
