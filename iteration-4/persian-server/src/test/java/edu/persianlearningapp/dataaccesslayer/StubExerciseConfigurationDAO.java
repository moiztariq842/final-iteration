package edu.persianlearningapp.dataaccesslayer;

import edu.persianlearningapp.dto.ExerciseType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Hand-written test stub: keeps each chapter's selected exercise types in a map. */
public class StubExerciseConfigurationDAO implements IExerciseConfigurationDAO {

    public final Map<String, List<ExerciseType>> rows = new HashMap<String, List<ExerciseType>>();

    @Override
    public List<ExerciseType> getExerciseTypesByChapter(String chapterId) {
        List<ExerciseType> types = rows.get(chapterId);
        return types == null ? new ArrayList<ExerciseType>() : new ArrayList<ExerciseType>(types);
    }

    @Override
    public void saveExerciseTypes(String chapterId, List<ExerciseType> exerciseTypes) {
        rows.put(chapterId, new ArrayList<ExerciseType>(exerciseTypes));
    }

    @Override
    public void deleteExerciseTypesByChapter(String chapterId) {
        rows.remove(chapterId);
    }
}
