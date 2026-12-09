package edu.persianlearningapp.dto;

/**
 * DTO for one glossary entry: a Persian word and its Urdu meaning (UC-04).
 * Every entry belongs to exactly one chapter (FR-GL-06).
 */
public class GlossaryEntryDTO {

    private String id;
    private String chapterId;
    private String persianWord;
    private String urduMeaning;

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

    @Override
    public String toString() {
        return persianWord + " = " + urduMeaning;
    }
}
