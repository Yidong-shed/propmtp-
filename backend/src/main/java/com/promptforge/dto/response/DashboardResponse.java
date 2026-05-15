package com.promptforge.dto.response;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data @Builder
public class DashboardResponse {

    private DashboardStats stats;
    private List<ModelUsageItem> modelUsage;
    private List<RecentActivityItem> recentActivities;

    @Data @Builder
    public static class DashboardStats {
        private long totalProjects;
        private long activePrompts;
        private long totalVersions;
        private long debugRuns;
    }

    @Data @Builder
    public static class ModelUsageItem {
        private String model;
        private long count;
    }

    @Data @Builder
    public static class RecentActivityItem {
        private String id;
        private String type;
        private String description;
        private String timestamp;
        private String user;
    }
}
