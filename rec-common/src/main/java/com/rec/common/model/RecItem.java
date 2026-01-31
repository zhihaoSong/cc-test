package com.rec.common.model;

import java.util.Map;

public class RecItem {
    private String itemId;
    private String itemType;
    private double score;
    private String recallSource;
    private Map<String, Object> features;

    public RecItem() {}

    public RecItem(String itemId, String itemType) {
        this.itemId = itemId;
        this.itemType = itemType;
    }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public String getRecallSource() { return recallSource; }
    public void setRecallSource(String recallSource) { this.recallSource = recallSource; }
    public Map<String, Object> getFeatures() { return features; }
    public void setFeatures(Map<String, Object> features) { this.features = features; }
}
