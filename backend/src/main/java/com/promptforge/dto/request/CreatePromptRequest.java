package com.promptforge.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;

@Data
public class CreatePromptRequest {

    @NotBlank @Size(min = 1, max = 200)
    private String name;

    private String description;

    @Size(max = 50)
    private String category;

    private List<String> tags;

    private String variableSchema;  // JSON string

    @NotBlank
    private String content;  // 初始 Prompt 模板内容

    private String defaultModel;
}
