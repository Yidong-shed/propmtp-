package com.promptforge.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data @Builder @AllArgsConstructor
public class PromptResponse {
    private String id;
    private String projectId;
    private String name;
    private String description;
    private String category;
    private List<String> tags;
    private String variableSchema;
    private String content;           // 当前版本的内容
    private Integer currentVersionNumber;
    private String currentVersionId;
    private String defaultModel;
    private String environment;
    private Instant createdAt;
    private Instant updatedAt;
}
