package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ComponentContentDTO;

import java.util.HashMap;
import java.util.Map;

/** Hand-written test stub: keeps component text in a map (componentId -> text). */
public class StubComponentContentDAO implements IComponentContentDAO {

    public final Map<String, String> rows = new HashMap<String, String>();

    @Override
    public ComponentContentDTO getContent(String componentId) {
        String text = rows.get(componentId);
        return text == null ? null : new ComponentContentDTO(componentId, text);
    }

    @Override
    public void saveContent(ComponentContentDTO content) {
        rows.put(content.getComponentId(), content.getText());
    }

    @Override
    public void deleteContent(String componentId) {
        rows.remove(componentId);
    }
}
