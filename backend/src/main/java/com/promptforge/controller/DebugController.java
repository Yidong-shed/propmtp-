package com.promptforge.controller;

import com.promptforge.dto.request.DebugRequest;
import com.promptforge.dto.response.ApiResponse;
import com.promptforge.llm.LLMProvider;
import com.promptforge.security.UserPrincipal;
import com.promptforge.service.DebugService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/debug")
@RequiredArgsConstructor
public class DebugController {

    private final DebugService debugService;

    @PostMapping("/run")
    public ResponseEntity<ApiResponse<LLMProvider.ChatResponse>> run(
            @Valid @RequestBody DebugRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        var result = debugService.run(
                request.getPromptId(), request.getVersionId(), request.getModel(),
                request.getParameters(), request.getInputVariables(), principal);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(
            @Valid @RequestBody DebugRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        SseEmitter emitter = new SseEmitter(300_000L);

        debugService.runStream(
                request.getPromptId(), request.getVersionId(), request.getModel(),
                request.getParameters(), request.getInputVariables(), principal,
                token -> {
                    try {
                        emitter.send(SseEmitter.event()
                                .name("token")
                                .data(token));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                },
                response -> {
                    try {
                        emitter.send(SseEmitter.event()
                                .name("complete")
                                .data(Map.of(
                                        "content", response.content(),
                                        "model", response.model(),
                                        "promptTokens", response.promptTokens(),
                                        "completionTokens", response.completionTokens(),
                                        "totalTokens", response.totalTokens(),
                                        "latencyMs", response.latencyMs()
                                )));
                        emitter.complete();
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                },
                error -> {
                    try {
                        emitter.send(SseEmitter.event()
                                .name("error")
                                .data(error.getMessage()));
                        emitter.complete();
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                }
        );

        return emitter;
    }
}
