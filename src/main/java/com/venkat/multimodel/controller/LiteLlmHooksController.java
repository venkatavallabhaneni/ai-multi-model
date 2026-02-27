package com.venkat.multimodel.controller;

import com.venkat.multimodel.api.dto.LiteLlmHookEvent;
import com.venkat.multimodel.service.ObservabilityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/hooks/litellm")
public class LiteLlmHooksController {

    private final ObservabilityService observabilityService;

    public LiteLlmHooksController(ObservabilityService observabilityService) {
        this.observabilityService = observabilityService;
    }

    @PostMapping("/pre-call")
    public ResponseEntity<?> preCall(@Valid @RequestBody LiteLlmHookEvent event) {
        observabilityService.saveAudit(event.getRequestId(), "LITELLM_PRE_CALL", coalesce(event.getMessage(), "LiteLLM pre-call hook"));
        return ResponseEntity.ok(Map.of("accepted", true));
    }

    @PostMapping("/post-call")
    public ResponseEntity<?> postCall(@Valid @RequestBody LiteLlmHookEvent event) {
        int in = event.getInputTokens() == null ? 0 : event.getInputTokens();
        int out = event.getOutputTokens() == null ? 0 : event.getOutputTokens();
        int total = event.getTotalTokens() == null ? (in + out) : event.getTotalTokens();
        BigDecimal cost = BigDecimal.valueOf(event.getCostUsd() == null ? 0.0 : event.getCostUsd());

        observabilityService.saveRequestMetric(
                coalesce(event.getRequestId(), "unknown"),
                "hook",
                coalesce(event.getModel(), "unknown"),
                coalesce(event.getModelVersion(), "unknown"),
                in,
                out,
                total,
                cost,
                coalesce(event.getStatus(), "UNKNOWN")
        );
        observabilityService.saveAudit(event.getRequestId(), "LITELLM_POST_CALL", coalesce(event.getMessage(), "LiteLLM post-call hook"));
        return ResponseEntity.ok(Map.of("accepted", true));
    }

    private String coalesce(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
