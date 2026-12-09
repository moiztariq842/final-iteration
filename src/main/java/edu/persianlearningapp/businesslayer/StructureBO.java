package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ChapterDTO;
import edu.persianlearningapp.dto.ChapterComponentDTO;
import edu.persianlearningapp.dataaccesslayer.ComponentType;
import edu.persianlearningapp.dataaccesslayer.DALException;
import edu.persianlearningapp.dataaccesslayer.IDALFacade;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Business Object for UC-02: Configure chapter structure.
 *
 * The administrator chooses which components a chapter uses and in what order.
 * The whole new structure is validated first; only a valid structure is saved,
 * so an invalid one leaves the last valid structure untouched (BR-06).
 */
public class StructureBO implements IStructureBO {

    private final IDALFacade dal;

    public StructureBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    /** FR-CS-01: the components an administrator can choose from. */
    @Override
    public List<ComponentType> getSupportedComponents() {
        return Collections.unmodifiableList(Arrays.asList(ComponentType.values()));
    }

    /** The saved structure of a chapter in order (empty list if nothing is saved yet). */
    @Override
    public List<ChapterComponentDTO> getChapterStructure(String chapterId) throws BusinessException {
        requireChapter(chapterId);
        try {
            return dal.getComponentsByChapter(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the chapter structure", e);
        }
    }

    /**
     * FR-CS-02, FR-CS-03, FR-CS-06: saves the selected components in the given order.
     * A component that was already in the chapter keeps its id, so its content is kept.
     * A component that is removed also has its content removed.
     * An empty list is allowed and clears the structure.
     */
    @Override
    public List<ChapterComponentDTO> saveChapterStructure(String chapterId, List<ComponentType> orderedTypes)
            throws BusinessException {
        requireChapter(chapterId);
        validateSelection(orderedTypes);

        List<ChapterComponentDTO> oldStructure = getChapterStructure(chapterId);
        Map<ComponentType, ChapterComponentDTO> oldByType = new HashMap<ComponentType, ChapterComponentDTO>();
        for (ChapterComponentDTO old : oldStructure) {
            oldByType.put(old.getType(), old);
        }

        List<ChapterComponentDTO> newStructure = new ArrayList<ChapterComponentDTO>();
        int position = 1;
        for (ComponentType type : orderedTypes) {
            ChapterComponentDTO old = oldByType.get(type);
            String id = (old != null) ? old.getId() : UUID.randomUUID().toString();
            newStructure.add(new ChapterComponentDTO(id, chapterId, type, position));
            position++;
        }

        try {
            for (ChapterComponentDTO old : oldStructure) {
                if (!orderedTypes.contains(old.getType())) {
                    dal.deleteContent(old.getId());
                }
            }
            dal.saveStructure(chapterId, newStructure);
        } catch (DALException e) {
            throw BusinessException.databaseError("saving the chapter structure", e);
        }
        return newStructure;
    }

    /** FR-CS-03: returns a NEW list with the component moved one place up (towards position 1). */
    @Override
    public List<ComponentType> moveComponentUp(List<ComponentType> order, ComponentType type) {
        return move(order, type, -1);
    }

    /** FR-CS-03: returns a NEW list with the component moved one place down. */
    @Override
    public List<ComponentType> moveComponentDown(List<ComponentType> order, ComponentType type) {
        return move(order, type, +1);
    }

    private List<ComponentType> move(List<ComponentType> order, ComponentType type, int step) {
        List<ComponentType> result = new ArrayList<ComponentType>(order);
        int from = result.indexOf(type);
        int to = from + step;
        if (from < 0 || to < 0 || to >= result.size()) {
            return result; // not in the list, or already at the top/bottom: no change
        }
        Collections.swap(result, from, to);
        return result;
    }

    /** Invalid configurations: missing list, empty slot, or the same component twice. */
    private void validateSelection(List<ComponentType> orderedTypes) throws BusinessException {
        if (orderedTypes == null) {
            throw new BusinessException("structure",
                    "حصوں کی فہرست موجود نہیں۔ (The component list is missing.)");
        }
        Set<ComponentType> seen = new HashSet<ComponentType>();
        for (ComponentType type : orderedTypes) {
            if (type == null) {
                throw new BusinessException("structure",
                        "فہرست میں ایک خالی حصہ ہے۔ (The list contains an empty component.)");
            }
            if (!seen.add(type)) {
                throw new BusinessException("structure",
                        "حصہ '" + type.getUrduLabel() + "' ایک سے زیادہ بار منتخب ہے۔\n"
                        + "(Component '" + type.getEnglishLabel() + "' is selected more than once.)");
            }
        }
    }

    private ChapterDTO requireChapter(String chapterId) throws BusinessException {
        if (chapterId == null || chapterId.trim().isEmpty()) {
            throw new BusinessException("chapter",
                    "براہ کرم پہلے ایک باب منتخب کریں۔ (Please select a chapter first.)");
        }
        ChapterDTO chapter;
        try {
            chapter = dal.getChapterById(chapterId);
        } catch (DALException e) {
            throw BusinessException.databaseError("loading the chapter", e);
        }
        if (chapter == null) {
            throw new BusinessException("chapter",
                    "یہ باب موجود نہیں ہے۔ (This chapter does not exist.)");
        }
        return chapter;
    }
}
