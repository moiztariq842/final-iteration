package edu.persianlearningapp.dto;

/**
 * DTO (Data Transfer Object) for a chapter.
 * Only carries data between layers - no business rules and no SQL here.
 * Used by UC-01 (and referenced by UC-02, UC-03, UC-04 through its id).
 */
public class ChapterDTO {

    private String id;      // system-generated unique identifier (FR-CH-02)
    private String title;   // administrator-provided title (FR-CH-02)

    public ChapterDTO() {
    }

    public ChapterDTO(String id, String title) {
        this.id = id;
        this.title = title;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
