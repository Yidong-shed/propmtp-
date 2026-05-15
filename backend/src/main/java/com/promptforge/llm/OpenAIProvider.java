package com.promptforge.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Component
public class OpenAIProvider implements LLMProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAIProvider.class);
    private final WebClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenAIProvider(@Value("${app.llm.openai-api-key:}") String apiKey,
                          @Value("${app.llm.openai-base-url:https://api.openai.com}") String baseUrl) {
        String key = (apiKey != null && !apiKey.isBlank()) ? apiKey : System.getenv("OPENAI_API_KEY");
        this.client = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + key)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        long start = System.currentTimeMillis();
        try {
            var messages = buildMessages(request);
            var body = buildRequestBody(request, messages, false);

            JsonNode node = client.post().uri("/v1/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(Duration.ofSeconds(120));

            long latency = System.currentTimeMillis() - start;

            String content = node.path("choices").get(0).path("message").path("content").asText("");
            JsonNode usage = node.path("usage");
            String model = node.path("model").asText(request.model());

            return new ChatResponse(model, content,
                    usage.path("prompt_tokens").asInt(0),
                    usage.path("completion_tokens").asInt(0),
                    usage.path("total_tokens").asInt(0),
                    latency);
        } catch (Exception e) {
            log.error("OpenAI chat error", e);
            throw new RuntimeException("OpenAI API call failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void chatStream(ChatRequest request, Consumer<String> onToken,
                           Consumer<ChatResponse> onComplete, Consumer<Throwable> onError) {
        long start = System.currentTimeMillis();
        try {
            var messages = buildMessages(request);
            var body = buildRequestBody(request, messages, true);

            StringBuilder full = new StringBuilder();
            String[] model = {request.model()};

            client.post().uri("/v1/chat/completions")
                    .bodyValue(body)
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .doOnNext(line -> {
                        for (String l : line.split("\n")) {
                            if (l.startsWith("data: ") && !l.equals("data: [DONE]")) {
                                try {
                                    JsonNode node = mapper.readTree(l.substring(6));
                                    String text = node.path("choices").get(0).path("delta").path("content").asText(null);
                                    if (text != null) {
                                        full.append(text);
                                        onToken.accept(text);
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
                        log.error("OpenAI stream error", e);
                        onError.accept(e);
                    })
                    .subscribe();
        } catch (Exception e) {
            log.error("OpenAI stream setup error", e);
            onError.accept(e);
        }
    }

    @Override
    public String providerName() {
        return "openai";
    }

    private List<Map<String, String>> buildMessages(ChatRequest request) {
        List<Map<String, String>> messages = new ArrayList<>();
        if (request.systemPrompt() != null) {
            messages.add(Map.of("role", "system", "content", request.systemPrompt()));
        }
        messages.add(Map.of("role", "user", "content", request.userMessage()));
        return messages;
    }

    private Map<String, Object> buildRequestBody(ChatRequest request, List<Map<String, String>> messages, boolean stream) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("model", request.model());
        body.put("messages", messages);
        if (request.temperature() != null) body.put("temperature", request.temperature());
        if (request.maxTokens() != null) body.put("max_tokens", request.maxTokens());
        if (stream) body.put("stream", true);
        return body;
    }
}
