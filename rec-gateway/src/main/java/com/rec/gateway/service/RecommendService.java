package com.rec.gateway.service;

import com.rec.common.model.*;
import com.rec.gateway.client.ServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
public class RecommendService {

    private final ServiceClient serviceClient;

    @Value("${pipeline.recall-limit:5000}")
    private int recallLimit;
    @Value("${pipeline.prerank-limit:500}")
    private int prerankLimit;
    @Value("${pipeline.rank-limit:100}")
    private int rankLimit;
    @Value("${pipeline.rerank-limit:50}")
    private int rerankLimit;
    @Value("${pipeline.mix-limit:20}")
    private int mixLimit;

    public RecommendService(ServiceClient serviceClient) {
        this.serviceClient = serviceClient;
    }

    public RecResponse recommend(RecRequest request) {
        String requestId = request.getRequestId() != null ? 
                request.getRequestId() : UUID.randomUUID().toString();
        UserContext userContext = request.getUserContext();
        int pageSize = request.getPageSize() > 0 ? request.getPageSize() : mixLimit;

        // Pipeline: Recall -> Prerank -> Rank -> Rerank -> Mix
        List<RecItem> recallItems = serviceClient.recall(userContext, recallLimit);
        List<RecItem> prerankItems = serviceClient.prerank(userContext, recallItems, prerankLimit);
        List<RecItem> rankItems = serviceClient.rank(userContext, prerankItems, rankLimit);
        List<RecItem> rerankItems = serviceClient.rerank(userContext, rankItems, rerankLimit);
        List<RecItem> mixItems = serviceClient.mix(userContext, rerankItems, pageSize);

        RecResponse response = new RecResponse();
        response.setRequestId(requestId);
        response.setItems(mixItems);
        response.setExpId("exp_default_v1");
        return response;
    }
}
