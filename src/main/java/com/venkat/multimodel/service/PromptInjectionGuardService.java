package com.venkat.multimodel.service;

import com.venkat.multimodel.config.GuardrailProperties;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class PromptInjectionGuardService {

    private final GuardrailProperties properties;

    public PromptInjectionGuardService(GuardrailProperties properties) {
        this.properties = properties;
    }

    public void validatePrompt(String prompt) {
        String normalized = prompt == null ? "" : prompt.toLowerCase(Locale.ROOT);
        for (String pattern : properties.getPromptInjectionPatterns()) {
            if (normalized.contains(pattern.toLowerCase(Locale.ROOT))) {
                throw new GuardrailViolationException("Prompt injection guardrail triggered by pattern: " + pattern);
            }
        }
    }
}
