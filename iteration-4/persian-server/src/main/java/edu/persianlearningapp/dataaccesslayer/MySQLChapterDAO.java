package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ChapterDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of IChapterDAO (UC-01).
 * Contains only SQL - all validation happens in ChapterBO.
 * Every SQLException is wrapped in a DALException so SQL never leaves this class.
 */
public class MySQLChapterDAO implements IChapterDAO {

    private static final String INSERT = "INSERT INTO chapters (id, title) VALUES (?, ?)";
    private static final String SELECT_ALL = "SELECT id, title, version FROM chapters ORDER BY created_at, id";
    private static final String SELECT_BY_ID = "SELECT id, title, version FROM chapters WHERE id = ?";
    private static final String UPDATE = "UPDATE chapters SET title = ?, version = version + 1 WHERE id = ? AND version = ?";
    private static final String DELETE = "DELETE FROM chapters WHERE id = ?";

    private final DatabaseConnection database;

    public MySQLChapterDAO(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public void addChapter(ChapterDTO chapter) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
                ps.setString(1, chapter.getId());
                ps.setString(2, chapter.getTitle());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not insert chapter " + chapter.getId(), e);
        }
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws DALException {
        List<ChapterDTO> chapters = new ArrayList<ChapterDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    chapters.add(toChapter(rs));
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load chapters", e);
        }
        return chapters;
    }

    @Override
    public ChapterDTO getChapterById(String chapterId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
                ps.setString(1, chapterId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? toChapter(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load chapter " + chapterId, e);
        }
    }

    @Override
    public boolean updateChapter(ChapterDTO chapter) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(UPDATE)) {
                ps.setString(1, chapter.getTitle());
                ps.setString(2, chapter.getId());
                ps.setInt(3, chapter.getVersion());                       // Iteration 4: optimistic locking
                boolean updated = ps.executeUpdate() > 0;
                if (updated) {
                    chapter.setVersion(chapter.getVersion() + 1);
                }
                return updated;
            }
        } catch (SQLException e) {
            throw new DALException("Could not update chapter " + chapter.getId(), e);
        }
    }

    @Override
    public boolean deleteChapter(String chapterId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(DELETE)) {
                ps.setString(1, chapterId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DALException("Could not delete chapter " + chapterId, e);
        }
    }

    private ChapterDTO toChapter(ResultSet rs) throws SQLException {
        ChapterDTO chapter = new ChapterDTO(rs.getString("id"), rs.getString("title"));
        chapter.setVersion(rs.getInt("version"));                     // Iteration 4
        return chapter;
    }
}
