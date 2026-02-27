package com.venkat.multimodel.service;

import com.venkat.multimodel.config.GuardrailProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class TokenCostGuardService {

    private static final BigDecimal GPT4O_MINI_INPUT_PER_1K = new BigDecimal("0.00015");
    private static final BigDecimal GPT4O_MINI_OUTPUT_PER_1K = new BigDecimal("0.00060");

    private final GuardrailProperties properties;

    public TokenCostGuardService(GuardrailProperties properties) {
        this.properties = properties;
    }

    public int estimateInputTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(text.length() / 4.0));
    }

    public BigDecimal estimateCostUsd(int inputTokens, int outputTokens) {
        BigDecimal input = GPT4O_MINI_INPUT_PER_1K.multiply(BigDecimal.valueOf(inputTokens)).divide(BigDecimal.valueOf(1000), 8, RoundingMode.HALF_UP);
        BigDecimal output = GPT4O_MINI_OUTPUT_PER_1K.multiply(BigDecimal.valueOf(outputTokens)).divide(BigDecimal.valueOf(1000), 8, RoundingMode.HALF_UP);
        return input.add(output).setScale(6, RoundingMode.HALF_UP);
    }

    public void assertTokenLimit(int estimatedInputTokens) {
        if (estimatedInputTokens > properties.getMaxTokens()) {
            throw new GuardrailViolationException("Token guardrail triggered. Estimated input tokens "
                    + estimatedInputTokens + " exceeds limit " + properties.getMaxTokens());
        }
    }

    public void assertCostLimit(BigDecimal estimatedCost) {
        if (estimatedCost.compareTo(BigDecimal.valueOf(properties.getMaxCostUsd())) > 0) {
            throw new GuardrailViolationException("Cost guardrail triggered. Estimated cost "
                    + estimatedCost + " exceeds limit " + properties.getMaxCostUsd());
        }
    }
}
