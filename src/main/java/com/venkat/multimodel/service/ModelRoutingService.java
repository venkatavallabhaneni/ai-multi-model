package com.venkat.multimodel.service;

import com.venkat.multimodel.api.dto.QueryRequest;
import com.venkat.multimodel.config.LiteLlmProperties;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

@Service
public class ModelRoutingService {

    private final LiteLlmProperties properties;
    private final LiteLlmGatewayService liteLlmGatewayService;

    public ModelRoutingService(LiteLlmProperties properties,
                               LiteLlmGatewayService liteLlmGatewayService) {
        this.properties = properties;
        this.liteLlmGatewayService = liteLlmGatewayService;
    }

    public RouteDecision selectRoute(QueryRequest request, String fullChatInput) {
        String primaryModel = properties.getRouting().getDefaultModel();
        String routeType = "general";
        String reason = "Semantic classifier defaulted to general route";

        try {
            String classifierOutput = liteLlmGatewayService.classifyRouteIntent(
                    fullChatInput,
                    properties.getRouting().getClassifierModel()
            );
            String normalizedDecision = normalizeDecision(classifierOutput);

            if ("reasoning".equals(normalizedDecision)) {
                primaryModel = properties.getRouting().getPremiumReasoningModel();
                routeType = "reasoning";
                reason = "Semantic classifier selected reasoning route";
            } else if ("summarization".equals(normalizedDecision)) {
                primaryModel = properties.getRouting().getCheapSummarizationModel();
                routeType = "summarization";
                reason = "Semantic classifier selected summarization route";
            } else {
                primaryModel = properties.getRouting().getDefaultModel();
                routeType = "general";
                reason = "Semantic classifier selected general route";
            }
        } catch (Exception ignored) {
            primaryModel = properties.getRouting().getDefaultModel();
            routeType = "general";
            reason = "Semantic classifier unavailable; fell back to default route";
        }

        List<String> orderedModels = new ArrayList<>();
        orderedModels.add(primaryModel);
        orderedModels.addAll(properties.getRouting().getFallbackModels());
        List<String> uniqueModelOrder = new ArrayList<>(new LinkedHashSet<>(orderedModels));

        return new RouteDecision(primaryModel, uniqueModelOrder, routeType, reason);
    }

    private String normalizeDecision(String classifierOutput) {
        String normalized = classifierOutput == null ? "" : classifierOutput.toLowerCase(Locale.ROOT).trim();
        if (normalized.contains("reasoning")) {
            return "reasoning";
        }
        if (normalized.contains("summarization") || normalized.contains("summary")) {
            return "summarization";
        }
        return "general";
    }

    public record RouteDecision(
            String selectedModel,
            List<String> modelAttempts,
            String routeType,
            String routeReason
    ) {
    }
}
