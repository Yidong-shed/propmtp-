package com.promptforge.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import java.time.Instant;

@Data @Builder @AllArgsConstructor
public class PromptVersionResponse {
    private String id;
    private String promptId;
    private Integer versionNumber;
    private String content;
    private String changelog;
    private String createdBy;
    private Boolean isCurrent;
    private Instant createdAt;
}
