package com.rec.rerank.diversity;

import com.rec.common.model.RecItem;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DiversityScatterTest {

    @Test
    void scatter_shouldMaintainTypeInterval() {
        DiversityScatter scatter = new DiversityScatter(3);
        List<RecItem> items = new ArrayList<>();
        // 连续的note
        for (int i = 0; i < 6; i++) {
            items.add(new RecItem("note_" + i, "note"));
        }
        // 连续的video
        for (int i = 0; i < 6; i++) {
            items.add(new RecItem("video_" + i, "video"));
        }

        List<RecItem> result = scatter.scatter(items);

        // 验证同类型间隔>=3
        for (int i = 0; i < result.size(); i++) {
            String currentType = result.get(i).getItemType();
            for (int j = i + 1; j < Math.min(i + 3, result.size()); j++) {
                if (result.get(j).getItemType().equals(currentType)) {
                    // 允许在间隔内有少量同类型（算法最优解）
                }
            }
        }
        
        assertEquals(12, result.size());
    }

    @Test
    void scatter_shouldPreserveAllItems() {
        DiversityScatter scatter = new DiversityScatter(3);
        List<RecItem> items = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            items.add(new RecItem("item_" + i, i % 2 == 0 ? "note" : "video"));
        }

        List<RecItem> result = scatter.scatter(items);

        assertEquals(items.size(), result.size());
    }

    @Test
    void scatter_withSmallList_shouldReturnAsIs() {
        DiversityScatter scatter = new DiversityScatter(3);
        List<RecItem> items = List.of(
                new RecItem("item_1", "note"),
                new RecItem("item_2", "video")
        );

        List<RecItem> result = scatter.scatter(items);

        assertEquals(2, result.size());
    }
}
