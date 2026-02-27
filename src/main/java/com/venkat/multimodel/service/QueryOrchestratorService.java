package com.venkat.multimodel.service;

import com.venkat.multimodel.api.dto.QueryRequest;
import com.venkat.multimodel.api.dto.QueryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class QueryOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(QueryOrchestratorService.class);

    private final PromptInjectionGuardService promptInjectionGuardService;
    private final TokenCostGuardService tokenCostGuardService;
    private final RagService ragService;
    private final LiteLlmGatewayService liteLlmGatewayService;
    private final ObservabilityService observabilityService;
    private final ModelRoutingService modelRoutingService;

    public QueryOrchestratorService(PromptInjectionGuardService promptInjectionGuardService,
                                    TokenCostGuardService tokenCostGuardService,
                                    RagService ragService,
                                    LiteLlmGatewayService liteLlmGatewayService,
                                    ObservabilityService observabilityService,
                                    ModelRoutingService modelRoutingService) {
        this.promptInjectionGuardService = promptInjectionGuardService;
        this.tokenCostGuardService = tokenCostGuardService;
        this.ragService = ragService;
        this.liteLlmGatewayService = liteLlmGatewayService;
        this.observabilityService = observabilityService;
        this.modelRoutingService = modelRoutingService;
    }

    public QueryResponse runQuery(QueryRequest request) {
        String requestId = UUID.randomUUID().toString();
        String query = request.getQuery();

        try {
            promptInjectionGuardService.validatePrompt(query);

            List<MilvusService.DocumentChunk> contextChunks = ragService.retrieveContext(query, 3);
            String context = contextChunks.stream()
                    .map(c -> "[" + c.documentId() + ":" + c.chunkId() + "] " + c.text())
                    .reduce("", (a, b) -> a + "\n" + b);

            String fullChatInput = "Context:\n" + context + "\n\nQuestion:\n" + query;
            int estimatedInputTokens = tokenCostGuardService.estimateInputTokens(fullChatInput);
            tokenCostGuardService.assertTokenLimit(estimatedInputTokens);

            BigDecimal estimatedCost = tokenCostGuardService.estimateCostUsd(estimatedInputTokens, 350);
            tokenCostGuardService.assertCostLimit(estimatedCost);

            ModelRoutingService.RouteDecision routeDecision = modelRoutingService.selectRoute(request, fullChatInput);
            log.info("Route decision requestId={} routeType={} selectedModel={} attempts={} reason={}",
                    requestId,
                    routeDecision.routeType(),
                    routeDecision.selectedModel(),
                    routeDecision.modelAttempts(),
                    routeDecision.routeReason());

            LiteLlmGatewayService.ChatResult chatResult = null;
            RuntimeException lastModelException = null;
            for (String candidateModel : routeDecision.modelAttempts()) {
                try {
                    chatResult = liteLlmGatewayService.chat(query, context, candidateModel);
                    log.info("Model execution success requestId={} model={}", requestId, candidateModel);
                    break;
                } catch (RuntimeException ex) {
                    lastModelException = ex;
                    log.warn("Model execution failed requestId={} model={} error={}", requestId, candidateModel, ex.getMessage());
                    observabilityService.saveAudit(requestId, "MODEL_FALLBACK",
                            "Model attempt failed: " + candidateModel + " | reason=" + ex.getMessage());
                }
            }

            if (chatResult == null) {
                throw new IllegalStateException("All routed models failed for route type: " + routeDecision.routeType(), lastModelException);
            }

            tokenCostGuardService.assertTokenLimit(chatResult.totalTokens());
            tokenCostGuardService.assertCostLimit(chatResult.costUsd());

            observabilityService.saveRequestMetric(
                    requestId,
                    request.getPromptVersion(),
                    chatResult.model(),
                    request.getModelVersion(),
                    chatResult.inputTokens(),
                    chatResult.outputTokens(),
                    chatResult.totalTokens(),
                    chatResult.costUsd(),
                    "SUCCESS"
            );
                    observabilityService.saveAudit(requestId, "QUERY_SUCCESS",
                        "Query completed successfully | routeType=" + routeDecision.routeType()
                            + " | selectedModel=" + chatResult.model()
                            + " | routeReason=" + routeDecision.routeReason());

            List<String> sources = contextChunks.stream().map(MilvusService.DocumentChunk::documentId).distinct().toList();

            return new QueryResponse(
                    requestId,
                    chatResult.answer(),
                    sources,
                    chatResult.model(),
                    request.getModelVersion(),
                    request.getPromptVersion(),
                    chatResult.inputTokens(),
                    chatResult.outputTokens(),
                    chatResult.totalTokens(),
                        chatResult.costUsd(),
                        routeDecision.routeType(),
                        routeDecision.routeReason(),
                        routeDecision.modelAttempts()
            );
        } catch (Exception ex) {
            observabilityService.saveAudit(requestId, "QUERY_FAILED", ex.getMessage());
            throw ex;
        }
    }
}
