package com.promptforge.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data @Builder @AllArgsConstructor
public class ProjectResponse {
    private String id;
    private String name;
    private String description;
    private OwnerInfo owner;
    private List<MemberInfo> members;
    private long promptCount;
    private Instant createdAt;
    private Instant updatedAt;

    @Data @Builder @AllArgsConstructor
    public static class OwnerInfo {
        private String id;
        private String username;
    }

    @Data @Builder @AllArgsConstructor
    public static class MemberInfo {
        private String id;
        private String username;
        private String email;
        private String role;
        private Instant joinedAt;
    }
}
