package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.GlossaryEntryDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of IGlossaryDAO (UC-04).
 */
public class MySQLGlossaryDAO implements IGlossaryDAO {

    private static final String COLUMNS = "SELECT id, chapter_id, persian_word, urdu_meaning, version FROM glossary_entries";
    private static final String INSERT =
            "INSERT INTO glossary_entries (id, chapter_id, persian_word, urdu_meaning) VALUES (?, ?, ?, ?)";
    private static final String SELECT_BY_CHAPTER = COLUMNS + " WHERE chapter_id = ? ORDER BY created_at, id";
    private static final String SELECT_BY_ID = COLUMNS + " WHERE id = ?";
    private static final String UPDATE =
            "UPDATE glossary_entries SET persian_word = ?, urdu_meaning = ?, version = version + 1"
            + " WHERE id = ? AND version = ?";   // Iteration 4: optimistic locking
    private static final String DELETE = "DELETE FROM glossary_entries WHERE id = ?";
    private static final String DELETE_BY_CHAPTER = "DELETE FROM glossary_entries WHERE chapter_id = ?";

    private final DatabaseConnection database;

    public MySQLGlossaryDAO(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public void addGlossaryEntry(GlossaryEntryDTO entry) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
                ps.setString(1, entry.getId());
                ps.setString(2, entry.getChapterId());
                ps.setString(3, entry.getPersianWord());
                ps.setString(4, entry.getUrduMeaning());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not insert glossary entry " + entry.getId(), e);
        }
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntriesByChapter(String chapterId) throws DALException {
        List<GlossaryEntryDTO> entries = new ArrayList<GlossaryEntryDTO>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_CHAPTER)) {
                ps.setString(1, chapterId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        entries.add(toEntry(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load glossary of chapter " + chapterId, e);
        }
        return entries;
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntryById(String entryId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
                ps.setString(1, entryId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? toEntry(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load glossary entry " + entryId, e);
        }
    }

    @Override
    public boolean updateGlossaryEntry(GlossaryEntryDTO entry) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(UPDATE)) {
                ps.setString(1, entry.getPersianWord());
                ps.setString(2, entry.getUrduMeaning());
                ps.setString(3, entry.getId());
                ps.setInt(4, entry.getVersion());
                boolean updated = ps.executeUpdate() > 0;
                if (updated) {
                    entry.setVersion(entry.getVersion() + 1);
                }
                return updated;
            }
        } catch (SQLException e) {
            throw new DALException("Could not update glossary entry " + entry.getId(), e);
        }
    }

    @Override
    public boolean deleteGlossaryEntry(String entryId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(DELETE)) {
                ps.setString(1, entryId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DALException("Could not delete glossary entry " + entryId, e);
        }
    }

    @Override
    public void deleteGlossaryEntriesByChapter(String chapterId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(DELETE_BY_CHAPTER)) {
                ps.setString(1, chapterId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not delete glossary of chapter " + chapterId, e);
        }
    }

    private GlossaryEntryDTO toEntry(ResultSet rs) throws SQLException {
        GlossaryEntryDTO entry = new GlossaryEntryDTO(
                rs.getString("id"),
                rs.getString("chapter_id"),
                rs.getString("persian_word"),
                rs.getString("urdu_meaning"));
        entry.setVersion(rs.getInt("version"));                       // Iteration 4
        return entry;
    }
}
