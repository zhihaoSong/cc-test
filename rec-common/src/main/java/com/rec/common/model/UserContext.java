package com.rec.common.model;

import java.util.List;
import java.util.Map;

public class UserContext {
    private String userId;
    private String deviceId;
    private List<String> recentItems;
    private Map<String, Double> interestTags;
    private String platform;

    public UserContext() {}

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public List<String> getRecentItems() { return recentItems; }
    public void setRecentItems(List<String> recentItems) { this.recentItems = recentItems; }
    public Map<String, Double> getInterestTags() { return interestTags; }
    public void setInterestTags(Map<String, Double> interestTags) { this.interestTags = interestTags; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
}
