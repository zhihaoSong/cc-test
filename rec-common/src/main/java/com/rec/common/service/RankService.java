package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface RankService {
    List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit);
}
