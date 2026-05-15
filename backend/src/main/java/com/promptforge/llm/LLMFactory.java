package com.promptforge.llm;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LLMFactory {

    private final List<LLMProvider> providers;

    public LLMFactory(List<LLMProvider> providers) {
        this.providers = providers;
    }

    public LLMProvider getProvider(String model) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Model must not be null or blank");
        }

        String lower = model.toLowerCase();

        if (lower.startsWith("gpt-") || lower.startsWith("o1") || lower.startsWith("o3") || lower.startsWith("o4")) {
            return findProvider("openai");
        }
        if (lower.startsWith("claude-")) {
            return findProvider("anthropic");
        }
        if (lower.startsWith("deepseek")) {
            return findProvider("deepseek");
        }

        throw new IllegalArgumentException("Unsupported model: " + model);
    }

    private LLMProvider findProvider(String name) {
        return providers.stream()
                .filter(p -> p.providerName().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No provider found: " + name));
    }
}
