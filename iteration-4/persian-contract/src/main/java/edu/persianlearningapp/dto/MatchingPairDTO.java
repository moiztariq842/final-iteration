package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO for one correct pair of a vocabulary-matching question (SRS 6.4):
 * the left item (usually the Persian word) and the right item (usually the Urdu meaning).
 */
public class MatchingPairDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String id;
    private String leftItem;
    private String rightItem;

    public MatchingPairDTO() {
    }

    public MatchingPairDTO(String id, String leftItem, String rightItem) {
        this.id = id;
        this.leftItem = leftItem;
        this.rightItem = rightItem;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLeftItem() {
        return leftItem;
    }

    public void setLeftItem(String leftItem) {
        this.leftItem = leftItem;
    }

    public String getRightItem() {
        return rightItem;
    }

    public void setRightItem(String rightItem) {
        this.rightItem = rightItem;
    }

    @Override
    public String toString() {
        return leftItem + " = " + rightItem;
    }
}
