package edu.persianlearningapp.dto;

import edu.persianlearningapp.dataaccesslayer.ComponentType;

/**
 * One section of a chapter as the learner reads it (UC-10): which component it is, its place in
 * the administrator-defined order (FR-LC-03) and its Persian or Urdu text (FR-LC-04).
 * A GLOSSARY section has no text of its own: the reading screen shows the chapter glossary there.
 */
public class ReadingSectionDTO {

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
