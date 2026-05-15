package com.promptforge.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddMemberRequest {

    @NotBlank
    private String username;  // 要添加的用户名

    @NotBlank
    private String role;      // EDITOR / VIEWER
}
