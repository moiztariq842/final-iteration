package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO for one glossary entry: a Persian word and its Urdu meaning (UC-04).
 * Every entry belongs to exactly one chapter (FR-GL-06).
 */
public class GlossaryEntryDTO implements Serializable, Versioned {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String id;
    private String chapterId;
    private String persianWord;
    private String urduMeaning;

    private int version;    // Iteration 4: row version for optimistic locking (0 for a new row)

    public GlossaryEntryDTO() {
    }

    public GlossaryEntryDTO(String id, String chapterId, String persianWord, String urduMeaning) {
        this.id = id;
        this.chapterId = chapterId;
        this.persianWord = persianWord;
        this.urduMeaning = urduMeaning;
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

    public String getPersianWord() {
        return persianWord;
    }

    public void setPersianWord(String persianWord) {
        this.persianWord = persianWord;
    }

    public String getUrduMeaning() {
        return urduMeaning;
    }

    public void setUrduMeaning(String urduMeaning) {
        this.urduMeaning = urduMeaning;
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
        return persianWord + " = " + urduMeaning;
    }
}
