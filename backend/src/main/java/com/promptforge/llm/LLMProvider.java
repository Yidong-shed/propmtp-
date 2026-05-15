package com.promptforge.llm;

import java.util.Map;
import java.util.function.Consumer;

public interface LLMProvider {

    ChatResponse chat(ChatRequest request);

    void chatStream(ChatRequest request, Consumer<String> onToken, Consumer<ChatResponse> onComplete, Consumer<Throwable> onError);

    String providerName();

    record ChatRequest(
            String model,
            String systemPrompt,
            String userMessage,
            Double temperature,
            Integer maxTokens,
            Map<String, Object> extraParams
    ) {
        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private String model;
            private String systemPrompt;
            private String userMessage;
            private Double temperature;
            private Integer maxTokens;
            private Map<String, Object> extraParams = Map.of();

            public Builder model(String v) { this.model = v; return this; }
            public Builder systemPrompt(String v) { this.systemPrompt = v; return this; }
            public Builder userMessage(String v) { this.userMessage = v; return this; }
            public Builder temperature(Double v) { this.temperature = v; return this; }
            public Builder maxTokens(Integer v) { this.maxTokens = v; return this; }
            public Builder extraParams(Map<String, Object> v) { this.extraParams = v; return this; }
            public ChatRequest build() { return new ChatRequest(model, systemPrompt, userMessage, temperature, maxTokens, extraParams); }
        }
    }

    record ChatResponse(
            String model,
            String content,
            Integer promptTokens,
            Integer completionTokens,
            Integer totalTokens,
            Long latencyMs
    ) {}
}
