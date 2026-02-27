package com.venkat.multimodel.api.dto;

import lombok.Data;

import java.util.Map;

@Data
public class LiteLlmHookEvent {

    private String requestId;
    private String eventType;
    private String model;
    private String modelVersion;
    private Integer inputTokens;
    private Integer outputTokens;
    private Integer totalTokens;
    private Double costUsd;
    private String status;
    private String message;
    private Map<String, Object> metadata;
}
