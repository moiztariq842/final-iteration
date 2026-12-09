package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO (Data Transfer Object) for a chapter.
 * Only carries data between layers - no business rules and no SQL here.
 * Used by UC-01 (and referenced by UC-02, UC-03, UC-04 through its id).
 */
public class ChapterDTO implements Serializable, Versioned {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String id;      // system-generated unique identifier (FR-CH-02)
    private String title;   // administrator-provided title (FR-CH-02)

    private int version;    // Iteration 4: row version for optimistic locking (0 for a new row)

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

    /** Iteration 4 (WP-01): the row version this copy was loaded with (optimistic locking). */
    @Override
    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public String toString() {
        return title;
    }
}
