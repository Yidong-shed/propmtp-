package com.promptforge.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Component
public class AnthropicProvider implements LLMProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicProvider.class);
    private final WebClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public AnthropicProvider(@Value("${app.llm.anthropic-api-key:}") String apiKey,
                             @Value("${app.llm.anthropic-base-url:https://api.anthropic.com}") String baseUrl) {
        String key = (apiKey != null && !apiKey.isBlank()) ? apiKey : System.getenv("ANTHROPIC_API_KEY");
        this.client = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("x-api-key", key)
                .defaultHeader("anthropic-version", "2023-06-01")
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        long start = System.currentTimeMillis();
        try {
            var body = buildRequestBody(request, false);

            JsonNode node = client.post().uri("/v1/messages")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(Duration.ofSeconds(120));

            long latency = System.currentTimeMillis() - start;

            String content = extractText(node.path("content"));
            JsonNode usage = node.path("usage");
            String model = node.path("model").asText(request.model());

            return new ChatResponse(model, content,
                    usage.path("input_tokens").asInt(0),
                    usage.path("output_tokens").asInt(0),
                    usage.path("input_tokens").asInt(0) + usage.path("output_tokens").asInt(0),
                    latency);
        } catch (Exception e) {
            log.error("Anthropic chat error", e);
            throw new RuntimeException("Anthropic API call failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void chatStream(ChatRequest request, Consumer<String> onToken,
                           Consumer<ChatResponse> onComplete, Consumer<Throwable> onError) {
        long start = System.currentTimeMillis();
        try {
            var body = buildRequestBody(request, true);

            StringBuilder full = new StringBuilder();
            String[] model = {request.model()};

            client.post().uri("/v1/messages")
                    .bodyValue(body)
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .doOnNext(line -> {
                        for (String l : line.split("\n")) {
                            if (l.startsWith("data: ")) {
                                try {
                                    JsonNode node = mapper.readTree(l.substring(6));
                                    String type = node.path("type").asText("");
                                    if ("content_block_delta".equals(type)) {
                                        String text = node.path("delta").path("text").asText(null);
                                        if (text != null) {
                                            full.append(text);
                                            onToken.accept(text);
                                        }
                                    }
                                    String m = node.path("model").asText(null);
                                    if (m != null) model[0] = m;
                                } catch (Exception ignored) {}
                            }
                        }
                    })
                    .doOnComplete(() -> {
                        long latency = System.currentTimeMillis() - start;
                        onComplete.accept(new ChatResponse(model[0], full.toString(), 0, 0, 0, latency));
                    })
                    .doOnError(e -> {
                        log.error("Anthropic stream error", e);
                        onError.accept(e);
                    })
                    .subscribe();
        } catch (Exception e) {
            log.error("Anthropic stream setup error", e);
            onError.accept(e);
        }
    }

    @Override
    public String providerName() {
        return "anthropic";
    }

    private Map<String, Object> buildRequestBody(ChatRequest request, boolean stream) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.model());
        body.put("max_tokens", request.maxTokens() != null ? request.maxTokens() : 1024);
        if (request.temperature() != null) body.put("temperature", request.temperature());
        if (request.systemPrompt() != null) body.put("system", request.systemPrompt());

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "user", "content", request.userMessage()));
        body.put("messages", messages);

        if (stream) body.put("stream", true);
        return body;
    }

    private String extractText(JsonNode contentArray) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode block : contentArray) {
            if ("text".equals(block.path("type").asText(""))) {
                sb.append(block.path("text").asText(""));
            }
        }
        return sb.toString();
    }
}
