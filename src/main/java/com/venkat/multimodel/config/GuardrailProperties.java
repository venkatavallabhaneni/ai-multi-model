package com.venkat.multimodel.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "guardrails")
public class GuardrailProperties {

    private double maxCostUsd;
    private int maxTokens;
    private List<String> promptInjectionPatterns = new ArrayList<>();
}
