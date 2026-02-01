package com.rec.gateway.controller;

import com.rec.common.model.RecRequest;
import com.rec.common.model.RecResponse;
import com.rec.gateway.service.RecommendService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    private final RecommendService recommendService;

    public RecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    @PostMapping
    public RecResponse recommend(@RequestBody RecRequest request) {
        return recommendService.recommend(request);
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
