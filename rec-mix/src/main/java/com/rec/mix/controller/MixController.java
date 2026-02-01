package com.rec.mix.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.MixService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mix")
public class MixController {

    private final MixService mixService;

    public MixController(MixService mixService) {
        this.mixService = mixService;
    }

    @PostMapping
    public List<RecItem> mix(@RequestBody Map<String, Object> request) {
        UserContext userContext = new UserContext();
        userContext.setUserId((String) request.get("userId"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> candidatesRaw = (List<Map<String, Object>>) request.get("candidates");
        List<RecItem> candidates = candidatesRaw.stream().map(m -> {
            RecItem item = new RecItem();
            item.setItemId((String) m.get("itemId"));
            item.setItemType((String) m.get("itemType"));
            item.setScore(((Number) m.getOrDefault("score", 0.0)).doubleValue());
            return item;
        }).toList();

        int limit = (int) request.getOrDefault("limit", 20);
        return mixService.mix(userContext, candidates, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
