package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-written test stub (no Mockito): keeps chapters in a map instead of MySQL.
 * Set {@code failing = true} to make every call throw, like a broken database.
 */
public class StubChapterDAO implements IChapterDAO {

    public final Map<String, ChapterDTO> rows = new LinkedHashMap<String, ChapterDTO>();
    public boolean failing = false;

    @Override
    public void addChapter(ChapterDTO chapter) throws DALException {
        check();
        rows.put(chapter.getId(), copy(chapter));
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws DALException {
        check();
        List<ChapterDTO> result = new ArrayList<ChapterDTO>();
        for (ChapterDTO chapter : rows.values()) {
            result.add(copy(chapter));
        }
        return result;
    }

    @Override
    public ChapterDTO getChapterById(String chapterId) throws DALException {
        check();
        ChapterDTO chapter = rows.get(chapterId);
        return chapter == null ? null : copy(chapter);
    }

    @Override
    public boolean updateChapter(ChapterDTO chapter) throws DALException {
        check();
        if (!rows.containsKey(chapter.getId())) {
            return false;
        }
        rows.put(chapter.getId(), copy(chapter));
        return true;
    }

    @Override
    public boolean deleteChapter(String chapterId) throws DALException {
        check();
        return rows.remove(chapterId) != null;
    }

    private void check() throws DALException {
        if (failing) {
            throw new DALException("Simulated database failure", null);
        }
    }

    private static ChapterDTO copy(ChapterDTO c) {
        return new ChapterDTO(c.getId(), c.getTitle());
    }
}
