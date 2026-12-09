package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * One section of a chapter as the learner reads it (UC-10): which component it is, its place in
 * the administrator-defined order (FR-LC-03) and its Persian or Urdu text (FR-LC-04).
 * A GLOSSARY section has no text of its own: the reading screen shows the chapter glossary there.
 */
public class ReadingSectionDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private final ComponentType type;
    private final int position;
    private final String text;

    public ReadingSectionDTO(ComponentType type, int position, String text) {
        this.type = type;
        this.position = position;
        this.text = text;
    }

    public ComponentType getType() {
        return type;
    }

    public int getPosition() {
        return position;
    }

    public String getText() {
        return text;
    }

    public boolean isGlossary() {
        return type == ComponentType.GLOSSARY;
    }
}
