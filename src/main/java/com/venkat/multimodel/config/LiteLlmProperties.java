package com.venkat.multimodel.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "litellm")
public class LiteLlmProperties {

    private String baseUrl;
    private String chatModel;
    private String embeddingModel;
    private String apiKey;
    private Routing routing = new Routing();

    @Getter
    @Setter
    public static class Routing {
        private String classifierModel = "route-classifier";
        private String premiumReasoningModel = "reasoning-premium";
        private String cheapSummarizationModel = "summarization-cheap";
        private String defaultModel = "chat-default";
        private List<String> fallbackModels = new ArrayList<>(List.of("chat-default", "local-fallback"));
    }
}
