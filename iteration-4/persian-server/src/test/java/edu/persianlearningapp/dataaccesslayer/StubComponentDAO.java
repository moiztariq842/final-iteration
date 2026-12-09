package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterComponentDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hand-written test stub: keeps chapter components in a map. */
public class StubComponentDAO implements IComponentDAO {

    public final Map<String, ChapterComponentDTO> rows = new LinkedHashMap<String, ChapterComponentDTO>();

    @Override
    public List<ChapterComponentDTO> getComponentsByChapter(String chapterId) {
        List<ChapterComponentDTO> result = new ArrayList<ChapterComponentDTO>();
        for (ChapterComponentDTO c : rows.values()) {
            if (c.getChapterId().equals(chapterId)) {
                result.add(copy(c));
            }
        }
        Collections.sort(result, new Comparator<ChapterComponentDTO>() {
            @Override
            public int compare(ChapterComponentDTO a, ChapterComponentDTO b) {
                return Integer.compare(a.getPosition(), b.getPosition());
            }
        });
        return result;
    }

    @Override
    public ChapterComponentDTO getComponentById(String componentId) {
        ChapterComponentDTO c = rows.get(componentId);
        return c == null ? null : copy(c);
    }

    @Override
    public void saveStructure(String chapterId, List<ChapterComponentDTO> components) {
        deleteComponentsByChapter(chapterId);
        for (ChapterComponentDTO c : components) {
            rows.put(c.getId(), copy(c));
        }
    }

    @Override
    public void deleteComponentsByChapter(String chapterId) {
        Iterator<ChapterComponentDTO> it = rows.values().iterator();
        while (it.hasNext()) {
            if (it.next().getChapterId().equals(chapterId)) {
                it.remove();
            }
        }
    }

    private static ChapterComponentDTO copy(ChapterComponentDTO c) {
        return new ChapterComponentDTO(c.getId(), c.getChapterId(), c.getType(), c.getPosition());
    }
}
