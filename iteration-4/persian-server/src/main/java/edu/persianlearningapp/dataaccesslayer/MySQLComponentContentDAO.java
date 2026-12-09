package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ComponentContentDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * MySQL implementation of IComponentContentDAO (UC-03).
 * Text is stored exactly as typed (utf8mb4 column, no trimming) so Persian
 * and Urdu characters are never lost or replaced (FR-CS-07).
 */
public class MySQLComponentContentDAO implements IComponentContentDAO {

    private static final String SELECT =
            "SELECT component_id, content FROM component_contents WHERE component_id = ?";
    private static final String UPSERT =
            "INSERT INTO component_contents (component_id, content) VALUES (?, ?)"
            + " ON DUPLICATE KEY UPDATE content = VALUES(content)";
    private static final String DELETE =
            "DELETE FROM component_contents WHERE component_id = ?";

    private final DatabaseConnection database;

    public MySQLComponentContentDAO(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public ComponentContentDTO getContent(String componentId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT)) {
                ps.setString(1, componentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new ComponentContentDTO(rs.getString("component_id"), rs.getString("content"));
                    }
                    return null;
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load content of component " + componentId, e);
        }
    }

    @Override
    public void saveContent(ComponentContentDTO content) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(UPSERT)) {
                ps.setString(1, content.getComponentId());
                ps.setString(2, content.getText());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not save content of component " + content.getComponentId(), e);
        }
    }

    @Override
    public void deleteContent(String componentId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(DELETE)) {
                ps.setString(1, componentId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not delete content of component " + componentId, e);
        }
    }
}
