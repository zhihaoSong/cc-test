package com.rec.common.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecItemTest {

    @Test
    void constructor_shouldSetIdAndType() {
        RecItem item = new RecItem("item_001", "note");
        
        assertEquals("item_001", item.getItemId());
        assertEquals("note", item.getItemType());
    }

    @Test
    void setScore_shouldUpdateScore() {
        RecItem item = new RecItem("item_001", "video");
        item.setScore(0.95);
        
        assertEquals(0.95, item.getScore(), 0.001);
    }

    @Test
    void setRecallSource_shouldTrackSource() {
        RecItem item = new RecItem("item_001", "note");
        item.setRecallSource("hot");
        
        assertEquals("hot", item.getRecallSource());
    }
}
