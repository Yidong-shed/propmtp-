package com.promptforge.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class DebugRequest {

    @NotNull
    private UUID promptId;

    private UUID versionId;

    @NotBlank
    private String model;

    private Map<String, Object> parameters;

    private Map<String, Object> inputVariables;
}
