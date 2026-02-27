package com.venkat.multimodel.api.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@AllArgsConstructor
public class QueryResponse {

    private final String requestId;
    private final String answer;
    private final List<String> sources;
    private final String model;
    private final String modelVersion;
    private final String promptVersion;
    private final int inputTokens;
    private final int outputTokens;
    private final int totalTokens;
    private final BigDecimal costUsd;
    private final String routeType;
    private final String routeReason;
    private final List<String> modelAttempts;
}
