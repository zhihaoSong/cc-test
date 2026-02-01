package com.rec.rerank.diversity;

import com.rec.common.model.RecItem;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class DiversityScatter {

    private final int typeInterval;

    public DiversityScatter(int typeInterval) {
        this.typeInterval = typeInterval;
    }

    public List<RecItem> scatter(List<RecItem> items) {
        if (items == null || items.size() <= typeInterval) {
            return items != null ? new ArrayList<>(items) : new ArrayList<>();
        }

        List<RecItem> result = new ArrayList<>();
        Map<String, Integer> typeLastPosition = new HashMap<>();

        for (RecItem item : items) {
            String type = item.getItemType();
            Integer lastPos = typeLastPosition.get(type);

            if (lastPos == null || result.size() - lastPos >= typeInterval) {
                result.add(item);
                typeLastPosition.put(type, result.size() - 1);
            } else {
                int insertPos = lastPos + typeInterval;
                if (insertPos >= result.size()) {
                    result.add(item);
                    typeLastPosition.put(type, result.size() - 1);
                } else {
                    result.add(insertPos, item);
                    updatePositions(typeLastPosition, insertPos);
                    typeLastPosition.put(type, insertPos);
                }
            }
        }

        return result;
    }

    private void updatePositions(Map<String, Integer> positions, int insertPos) {
        for (Map.Entry<String, Integer> entry : positions.entrySet()) {
            if (entry.getValue() >= insertPos) {
                entry.setValue(entry.getValue() + 1);
            }
        }
    }
}
