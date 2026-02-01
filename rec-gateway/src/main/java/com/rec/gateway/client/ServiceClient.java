package com.rec.gateway.client;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@Component
public class ServiceClient {

    private final RestTemplate restTemplate;
    
    @Value("${services.recall.url}")
    private String recallUrl;
    @Value("${services.prerank.url}")
    private String prerankUrl;
    @Value("${services.rank.url}")
    private String rankUrl;
    @Value("${services.rerank.url}")
    private String rerankUrl;
    @Value("${services.mix.url}")
    private String mixUrl;

    public ServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public List<RecItem> recall(UserContext userContext, int limit) {
        return callService(recallUrl + "/api/recall?limit=" + limit, userContext);
    }

    public List<RecItem> prerank(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(prerankUrl + "/api/prerank", userContext, candidates, limit);
    }

    public List<RecItem> rank(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(rankUrl + "/api/rank", userContext, candidates, limit);
    }

    public List<RecItem> rerank(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(rerankUrl + "/api/rerank", userContext, candidates, limit);
    }

    public List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit) {
        return callServiceWithCandidates(mixUrl + "/api/mix", userContext, candidates, limit);
    }

    private List<RecItem> callService(String url, UserContext userContext) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<UserContext> request = new HttpEntity<>(userContext, headers);

            ResponseEntity<List<RecItem>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request,
                    new ParameterizedTypeReference<List<RecItem>>() {});

            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<RecItem> callServiceWithCandidates(String url, UserContext userContext, 
                                                     List<RecItem> candidates, int limit) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("userId", userContext.getUserId());
            body.put("candidates", candidates);
            body.put("limit", limit);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<List<RecItem>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request,
                    new ParameterizedTypeReference<List<RecItem>>() {});

            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
