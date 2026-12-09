package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.GlossaryEntryDTO;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hand-written test stub: keeps glossary entries in insertion order. */
public class StubGlossaryDAO implements IGlossaryDAO {

    public final Map<String, GlossaryEntryDTO> rows = new LinkedHashMap<String, GlossaryEntryDTO>();

    @Override
    public void addGlossaryEntry(GlossaryEntryDTO entry) {
        rows.put(entry.getId(), copy(entry));
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntriesByChapter(String chapterId) {
        List<GlossaryEntryDTO> result = new ArrayList<GlossaryEntryDTO>();
        for (GlossaryEntryDTO e : rows.values()) {
            if (e.getChapterId().equals(chapterId)) {
                result.add(copy(e));
            }
        }
        return result;
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntryById(String entryId) {
        GlossaryEntryDTO e = rows.get(entryId);
        return e == null ? null : copy(e);
    }

    @Override
    public boolean updateGlossaryEntry(GlossaryEntryDTO entry) {
        if (!rows.containsKey(entry.getId())) {
            return false;
        }
        rows.put(entry.getId(), copy(entry));
        return true;
    }

    @Override
    public boolean deleteGlossaryEntry(String entryId) {
        return rows.remove(entryId) != null;
    }

    @Override
    public void deleteGlossaryEntriesByChapter(String chapterId) {
        Iterator<GlossaryEntryDTO> it = rows.values().iterator();
        while (it.hasNext()) {
            if (it.next().getChapterId().equals(chapterId)) {
                it.remove();
            }
        }
    }

    private static GlossaryEntryDTO copy(GlossaryEntryDTO e) {
        return new GlossaryEntryDTO(e.getId(), e.getChapterId(), e.getPersianWord(), e.getUrduMeaning());
    }
}
