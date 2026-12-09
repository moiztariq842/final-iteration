package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MySQL implementation of IExerciseConfigurationDAO: which exercise types a chapter uses.
 */
public class MySQLExerciseConfigurationDAO implements IExerciseConfigurationDAO {

    private static final String SELECT =
            "SELECT exercise_type FROM chapter_exercise_types WHERE chapter_id = ?";
    private static final String INSERT =
            "INSERT INTO chapter_exercise_types (chapter_id, exercise_type) VALUES (?, ?)";
    private static final String DELETE = "DELETE FROM chapter_exercise_types WHERE chapter_id = ?";

    private final DatabaseConnection database;

    public MySQLExerciseConfigurationDAO(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public List<ExerciseType> getExerciseTypesByChapter(String chapterId) throws DALException {
        List<ExerciseType> types = new ArrayList<ExerciseType>();
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(SELECT)) {
                ps.setString(1, chapterId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        types.add(ExerciseType.valueOf(rs.getString("exercise_type")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DALException("Could not load exercise types of chapter " + chapterId, e);
        }
        Collections.sort(types); // always in the order of the ExerciseType enum
        return types;
    }

    /** Replaces the selection in one transaction, so a failure keeps the old selection. */
    @Override
    public void saveExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement delete = conn.prepareStatement(DELETE)) {
                    delete.setString(1, chapterId);
                    delete.executeUpdate();
                }
                try (PreparedStatement insert = conn.prepareStatement(INSERT)) {
                    for (ExerciseType type : exerciseTypes) {
                        insert.setString(1, chapterId);
                        insert.setString(2, type.name());
                        insert.executeUpdate();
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
            throw new DALException("Could not save exercise types of chapter " + chapterId, e);
        }
    }

    @Override
    public void deleteExerciseTypesByChapter(String chapterId) throws DALException {
        try (Connection conn = database.getConnection()) {   // Iteration 4: closed when the operation ends
            try (PreparedStatement ps = conn.prepareStatement(DELETE)) {
                ps.setString(1, chapterId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DALException("Could not delete exercise types of chapter " + chapterId, e);
        }
    }
}
