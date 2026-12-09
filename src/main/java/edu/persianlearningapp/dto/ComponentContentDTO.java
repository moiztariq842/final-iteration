package edu.persianlearningapp.dto;

/**
 * DTO for the Persian / Urdu text written inside one chapter component (UC-03).
 * One component has at most one content record, linked by the component id.
 */
public class ComponentContentDTO {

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
