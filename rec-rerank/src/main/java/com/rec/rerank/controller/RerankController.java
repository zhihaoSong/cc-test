package com.rec.rerank.controller;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RerankService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rerank")
public class RerankController {

    private final RerankService rerankService;

    public RerankController(RerankService rerankService) {
        this.rerankService = rerankService;
    }

    @PostMapping
    public List<RecItem> rerank(@RequestBody Map<String, Object> request) {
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

        int limit = (int) request.getOrDefault("limit", 50);
        return rerankService.rerank(userContext, candidates, limit);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
