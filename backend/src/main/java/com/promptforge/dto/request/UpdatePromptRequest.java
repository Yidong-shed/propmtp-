package com.promptforge.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;

@Data
public class UpdatePromptRequest {

    @Size(min = 1, max = 200)
    private String name;

    private String description;

    @Size(max = 50)
    private String category;

    private List<String> tags;

    private String variableSchema;

    private String content;     // 新 Prompt 内容 → 触发版本快照

    private String changelog;   // 变更说明

    private String defaultModel;
}
