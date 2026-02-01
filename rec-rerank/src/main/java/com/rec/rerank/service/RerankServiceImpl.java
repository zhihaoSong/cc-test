package com.rec.rerank.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.RerankService;
import com.rec.rerank.diversity.DiversityScatter;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RerankServiceImpl implements RerankService {

    private final DiversityScatter diversityScatter;

    public RerankServiceImpl(DiversityScatter diversityScatter) {
        this.diversityScatter = diversityScatter;
    }

    @Override
    public List<RecItem> rerank(UserContext userContext, List<RecItem> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        // Step 1: 规则过滤（低分内容）
        List<RecItem> filtered = candidates.stream()
                .filter(item -> item.getScore() > 0.1)
                .collect(Collectors.toList());

        // Step 2: 多样性打散
        List<RecItem> scattered = diversityScatter.scatter(filtered);

        // Step 3: 截断
        return scattered.stream()
                .limit(limit)
                .collect(Collectors.toList());
    }
}
