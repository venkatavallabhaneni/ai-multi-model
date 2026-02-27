package com.venkat.multimodel.service;

import com.venkat.multimodel.config.LiteLlmProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class LiteLlmGatewayService {

    private final WebClient webClient;
    private final LiteLlmProperties properties;
    private final TokenCostGuardService tokenCostGuardService;

    public LiteLlmGatewayService(WebClient webClient,
                                 LiteLlmProperties properties,
                                 TokenCostGuardService tokenCostGuardService) {
        this.webClient = webClient;
        this.properties = properties;
        this.tokenCostGuardService = tokenCostGuardService;
    }

    public List<Double> embed(String text) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", properties.getEmbeddingModel());
        payload.put("input", text);

        Map<?, ?> response = webClient.post()
                .uri(properties.getBaseUrl() + "/v1/embeddings")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(Map.class)
                .blockOptional()
                .orElseThrow(() -> new IllegalStateException("No embedding response from LiteLLM"));

        Object dataObj = response.get("data");
        if (!(dataObj instanceof List<?> dataList) || dataList.isEmpty()) {
            throw new IllegalStateException("Invalid embedding response payload");
        }

        Object first = dataList.get(0);
        if (!(first instanceof Map<?, ?> row)) {
            throw new IllegalStateException("Invalid embedding data row");
        }

        Object embeddingObj = row.get("embedding");
        if (!(embeddingObj instanceof List<?> embeddingList)) {
            throw new IllegalStateException("Embedding vector missing");
        }

        List<Double> vector = new ArrayList<>(embeddingList.size());
        for (Object value : embeddingList) {
            if (value instanceof Number n) {
                vector.add(n.doubleValue());
            }
        }
        return vector;
    }

    public ChatResult chat(String query, String context, String model) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "You are a concise enterprise assistant. Use supplied context for RAG answers."));
        messages.add(Map.of("role", "user", "content", "Context:\n" + context + "\n\nQuestion:\n" + query));

        Map<String, Object> payload = new HashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("temperature", 0.2);

        Map<?, ?> response = webClient.post()
                .uri(properties.getBaseUrl() + "/v1/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(Map.class)
                .blockOptional()
                .orElseThrow(() -> new IllegalStateException("No chat response from LiteLLM"));

        String answer = extractAnswer(response);
        int inputTokens = extractUsageInt(response, "prompt_tokens");
        int outputTokens = extractUsageInt(response, "completion_tokens");
        int totalTokens = extractUsageInt(response, "total_tokens");

        BigDecimal responseCost = extractResponseCost(response);
        if (responseCost == null) {
            responseCost = tokenCostGuardService.estimateCostUsd(inputTokens, outputTokens);
        }

        return new ChatResult(answer, inputTokens, outputTokens, totalTokens, responseCost, model);
    }

    public String classifyRouteIntent(String fullChatInput, String model) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of(
                "role", "system",
                "content", "You are a routing classifier. Classify user intent into exactly one label: reasoning, summarization, or general. Respond with one word only."
        ));
        messages.add(Map.of("role", "user", "content", fullChatInput));

        Map<String, Object> payload = new HashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("temperature", 0.0);
        payload.put("max_tokens", 8);

        Map<?, ?> response = webClient.post()
                .uri(properties.getBaseUrl() + "/v1/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(Map.class)
                .blockOptional()
                .orElseThrow(() -> new IllegalStateException("No route-classifier response from LiteLLM"));

        return extractAnswer(response);
    }

    private String extractAnswer(Map<?, ?> response) {
        Object choicesObj = response.get("choices");
        if (!(choicesObj instanceof List<?> choices) || choices.isEmpty()) {
            return "";
        }
        Object firstChoice = choices.get(0);
        if (!(firstChoice instanceof Map<?, ?> choiceMap)) {
            return "";
        }
        Object messageObj = choiceMap.get("message");
        if (!(messageObj instanceof Map<?, ?> msgMap)) {
            return "";
        }
        Object content = msgMap.get("content");
        return content == null ? "" : content.toString();
    }

    private int extractUsageInt(Map<?, ?> response, String key) {
        Object usageObj = response.get("usage");
        if (!(usageObj instanceof Map<?, ?> usage)) {
            return 0;
        }
        Object value = usage.get(key);
        if (value instanceof Number n) {
            return n.intValue();
        }
        return 0;
    }

    private BigDecimal extractResponseCost(Map<?, ?> response) {
        Object cost = response.get("response_cost");
        if (cost instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue()).setScale(6, RoundingMode.HALF_UP);
        }
        return null;
    }

    public record ChatResult(String answer,
                             int inputTokens,
                             int outputTokens,
                             int totalTokens,
                             BigDecimal costUsd,
                             String model) {
    }
}
