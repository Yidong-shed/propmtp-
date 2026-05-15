package com.promptforge.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.promptforge.entity.DebugLog;
import com.promptforge.entity.Prompt;
import com.promptforge.entity.PromptVersion;
import com.promptforge.exception.ForbiddenException;
import com.promptforge.exception.NotFoundException;
import com.promptforge.llm.LLMFactory;
import com.promptforge.llm.LLMProvider;
import com.promptforge.repository.DebugLogRepository;
import com.promptforge.repository.ProjectMemberRepository;
import com.promptforge.repository.PromptRepository;
import com.promptforge.repository.PromptVersionRepository;
import com.promptforge.repository.UserRepository;
import com.promptforge.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class DebugService {

    private static final Logger log = LoggerFactory.getLogger(DebugService.class);
    private final PromptRepository promptRepository;
    private final PromptVersionRepository versionRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final DebugLogRepository debugLogRepository;
    private final LLMFactory llmFactory;
    private final ObjectMapper objectMapper;

    @Transactional
    public LLMProvider.ChatResponse run(UUID promptId, UUID versionId, String model,
                                         Map<String, Object> parameters,
                                         Map<String, Object> inputVariables,
                                         UserPrincipal principal) {
        var context = prepare(promptId, versionId, principal);
        String rendered = renderTemplate(context.content(), inputVariables);

        LLMProvider provider = llmFactory.getProvider(model);
        var request = LLMProvider.ChatRequest.builder()
                .model(model)
                .systemPrompt(null)
                .userMessage(rendered)
                .temperature(parameters != null && parameters.containsKey("temperature")
                        ? ((Number) parameters.get("temperature")).doubleValue() : null)
                .maxTokens(parameters != null && parameters.containsKey("max_tokens")
                        ? ((Number) parameters.get("max_tokens")).intValue() : null)
                .build();

        var response = provider.chat(request);
        saveLog(context.promptVersion(), model, parameters, inputVariables, response, principal);
        return response;
    }

    @Transactional
    public void runStream(UUID promptId, UUID versionId, String model,
                          Map<String, Object> parameters,
                          Map<String, Object> inputVariables,
                          UserPrincipal principal,
                          Consumer<String> onToken,
                          Consumer<LLMProvider.ChatResponse> onComplete,
                          Consumer<Throwable> onError) {
        var context = prepare(promptId, versionId, principal);
        String rendered = renderTemplate(context.content(), inputVariables);

        LLMProvider provider = llmFactory.getProvider(model);
        var request = LLMProvider.ChatRequest.builder()
                .model(model)
                .systemPrompt(null)
                .userMessage(rendered)
                .temperature(parameters != null && parameters.containsKey("temperature")
                        ? ((Number) parameters.get("temperature")).doubleValue() : null)
                .maxTokens(parameters != null && parameters.containsKey("max_tokens")
                        ? ((Number) parameters.get("max_tokens")).intValue() : null)
                .build();

        CompletableFuture.runAsync(() -> {
            provider.chatStream(request, onToken, response -> {
                saveLog(context.promptVersion(), model, parameters, inputVariables, response, principal);
                onComplete.accept(response);
            }, onError);
        });
    }

    private DebugContext prepare(UUID promptId, UUID versionId, UserPrincipal principal) {
        Prompt prompt = promptRepository.findById(promptId)
                .orElseThrow(() -> new NotFoundException("Prompt not found"));

        if (!memberRepository.existsByProjectIdAndUserId(prompt.getProject().getId(), principal.getId())) {
            throw new ForbiddenException("You do not have access to this project");
        }

        PromptVersion version;
        if (versionId != null) {
            version = versionRepository.findById(versionId)
                    .orElseThrow(() -> new NotFoundException("Version not found"));
            if (!version.getPrompt().getId().equals(promptId)) {
                throw new NotFoundException("Version does not belong to this prompt");
            }
        } else {
            version = versionRepository.findById(prompt.getCurrentVersionId())
                    .orElseThrow(() -> new NotFoundException("No current version found"));
        }

        return new DebugContext(prompt, version, version.getContent());
    }

    private String renderTemplate(String template, Map<String, Object> variables) {
        if (variables == null || variables.isEmpty()) {
            return template;
        }
        String result = template;
        for (var entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}",
                    entry.getValue() != null ? entry.getValue().toString() : "");
        }
        return result;
    }

    @Transactional
    void saveLog(PromptVersion version, String model, Map<String, Object> parameters,
                 Map<String, Object> inputVariables, LLMProvider.ChatResponse response,
                 UserPrincipal principal) {
        try {
            DebugLog log = DebugLog.builder()
                    .promptVersion(version)
                    .model(model)
                    .parameters(parameters != null ? objectMapper.writeValueAsString(parameters) : null)
                    .inputVariables(inputVariables != null ? objectMapper.writeValueAsString(inputVariables) : null)
                    .output(response.content())
                    .tokenUsage(objectMapper.writeValueAsString(Map.of(
                            "prompt_tokens", response.promptTokens(),
                            "completion_tokens", response.completionTokens(),
                            "total_tokens", response.totalTokens()
                    )))
                    .latencyMs(response.latencyMs() != null ? response.latencyMs().intValue() : null)
                    .createdBy(userRepository.getReferenceById(principal.getId()))
                    .build();
            debugLogRepository.save(log);
        } catch (JsonProcessingException e) {
            log.error("Failed to save debug log", e);
        }
    }

    private record DebugContext(Prompt prompt, PromptVersion promptVersion, String content) {}
}
