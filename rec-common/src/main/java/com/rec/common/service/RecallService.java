package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface RecallService {
    List<RecItem> recall(UserContext userContext, int limit);
}
