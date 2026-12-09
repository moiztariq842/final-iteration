package edu.persianlearningapp.dto;

import java.io.Serializable;

/**
 * DTO for the Persian / Urdu text written inside one chapter component (UC-03).
 * One component has at most one content record, linked by the component id.
 */
public class ComponentContentDTO implements Serializable {

    /** Iteration 4 (WP-01): sent between client and server, so the class version is fixed. */
    private static final long serialVersionUID = 1L;

    private String componentId;
    private String text;

    public ComponentContentDTO() {
    }

    public ComponentContentDTO(String componentId, String text) {
        this.componentId = componentId;
        this.text = text;
    }

    public String getComponentId() {
        return componentId;
    }

    public void setComponentId(String componentId) {
        this.componentId = componentId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
