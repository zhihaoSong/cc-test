package com.rec.common.model;

import java.util.List;

public class RecResponse {
    private String requestId;
    private List<RecItem> items;
    private String nextCursor;
    private String expId;

    public RecResponse() {}

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public List<RecItem> getItems() { return items; }
    public void setItems(List<RecItem> items) { this.items = items; }
    public String getNextCursor() { return nextCursor; }
    public void setNextCursor(String nextCursor) { this.nextCursor = nextCursor; }
    public String getExpId() { return expId; }
    public void setExpId(String expId) { this.expId = expId; }
}
