package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ComponentType;

import edu.persianlearningapp.dto.ChapterComponentDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * MySQL implementation of IComponentDAO (UC-02 chapter structure).
 *
 * saveStructure() runs in ONE transaction: either the whole new structure is saved
 * or nothing changes (NFR-RL-02). Kept components are UPDATED, not deleted and
 * re-inserted, so their content in component_contents is never lost.
 */
public class MySQLComponentDAO implements IComponentDAO {

    private static final String COLUMNS = "SELECT id, chapter_id, component_type, sort_order FROM chapter_components";
    private static final String SELECT_BY_CHAPTER = COLUMNS + " WHERE chapter_id = ? ORDER BY sort_order";
    private static final String SELECT_BY_ID = COLUMNS + " WHERE id = ?";
    private static final String DELETE_ONE = "DELETE FROM chapter_components WHERE id = ?";
    private static final String DELETE_BY_CHAPTER = "DELETE FROM chapter_components WHERE chapter_id = ?";
    private static final String UPDATE_ORDER = "UPDATE chapter_components SET sort_order = ? WHERE id = ?";
    private static final String INSERT =
            "INSERT INTO chapter_components (id, chapter_id, component_type, sort_order) VALUES (?, ?, ?, ?)";

    private final DatabaseConnection database;

    public MySQLComponentDAO(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public List<ChapterComponentDTO> getComponentsByChapter(String chapterId) throws DALException {
        try {
            try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
                return readComponents(conn, chapterId);
            }
        } catch (SQLException e) {
            throw new DALException("Could not load components of chapter " + chapterId, e);
        }
    }

    @Override
    public ChapterComponentDTO getComponentById(String componentId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
                ps.setString(1, componentId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? toComponent(rs) : null;
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load component " + componentId, e);
        }
    }

    @Override
    public void saveStructure(String chapterId, List<ChapterComponentDTO> components) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Set<String> storedIds = new HashSet<String>();
                for (ChapterComponentDTO stored : readComponents(conn, chapterId)) {
                    storedIds.add(stored.getId());
                }
                Set<String> newIds = new HashSet<String>();
                for (ChapterComponentDTO component : components) {
                    newIds.add(component.getId());
                }

                // 1. remove components the administrator took out (content is removed by ON DELETE CASCADE)
                try (PreparedStatement delete = conn.prepareStatement(DELETE_ONE)) {
                    for (String storedId : storedIds) {
                        if (!newIds.contains(storedId)) {
                            delete.setString(1, storedId);
                            delete.executeUpdate();
                        }
                    }
                }

                // 2. update the order of kept components, insert the new ones
                try (PreparedStatement update = conn.prepareStatement(UPDATE_ORDER);
                     PreparedStatement insert = conn.prepareStatement(INSERT)) {
                    for (ChapterComponentDTO component : components) {
                        if (storedIds.contains(component.getId())) {
                            update.setInt(1, component.getPosition());
                            update.setString(2, component.getId());
                            update.executeUpdate();
                        } else {
                            insert.setString(1, component.getId());
                            insert.setString(2, chapterId);
                            insert.setString(3, component.getType().name());
                            insert.setInt(4, component.getPosition());
                            insert.executeUpdate();
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException e) {
            throw new DALException("Could not save structure of chapter " + chapterId, e);
        }
    }

    @Override
    public void deleteComponentsByChapter(String chapterId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(DELETE_BY_CHAPTER)) {
                ps.setString(1, chapterId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not delete components of chapter " + chapterId, e);
        }
    }

    private List<ChapterComponentDTO> readComponents(Connection conn, String chapterId) throws SQLException {
        List<ChapterComponentDTO> components = new ArrayList<ChapterComponentDTO>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BY_CHAPTER)) {
            ps.setString(1, chapterId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    components.add(toComponent(rs));
                }
            }
        }
        return components;
    }

    private ChapterComponentDTO toComponent(ResultSet rs) throws SQLException {
        return new ChapterComponentDTO(
                rs.getString("id"),
                rs.getString("chapter_id"),
                ComponentType.valueOf(rs.getString("component_type")),
                rs.getInt("sort_order"));
    }
}
