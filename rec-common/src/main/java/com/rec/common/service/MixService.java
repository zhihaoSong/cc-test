package com.rec.common.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import java.util.List;

public interface MixService {
    List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit);
}
