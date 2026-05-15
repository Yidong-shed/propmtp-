package com.promptforge.service;

import com.promptforge.dto.response.DashboardResponse;
import com.promptforge.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProjectRepository projectRepository;
    private final PromptRepository promptRepository;
    private final PromptVersionRepository versionRepository;
    private final DebugLogRepository debugLogRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID userId) {
        long totalProjects = projectRepository.countByUserAccess(userId);
        long activePrompts = promptRepository.count();
        long totalVersions = versionRepository.count();
        long debugRuns = debugLogRepository.count();

        DashboardResponse.DashboardStats stats = DashboardResponse.DashboardStats.builder()
                .totalProjects(totalProjects)
                .activePrompts(activePrompts)
                .totalVersions(totalVersions)
                .debugRuns(debugRuns)
                .build();

        List<Object[]> modelRows = debugLogRepository.countByModel();
        List<DashboardResponse.ModelUsageItem> modelUsage = new ArrayList<>();
        Map<String, String> colorMap = Map.of(
                "deepseek-chat", "#4f46e5",
                "deepseek-reasoner", "#8b5cf6",
                "gpt-4o", "#10b981",
                "gpt-4o-mini", "#f59e0b",
                "claude-sonnet-4-5-20250929", "#ef4444"
        );
        Map<String, String> labelMap = Map.of(
                "deepseek-chat", "DeepSeek V3",
                "deepseek-reasoner", "DeepSeek R1",
                "gpt-4o", "GPT-4o",
                "gpt-4o-mini", "GPT-4o Mini",
                "claude-sonnet-4-5-20250929", "Claude Sonnet 4.5"
        );
        for (Object[] row : modelRows) {
            String model = (String) row[0];
            long count = (Long) row[1];
            modelUsage.add(DashboardResponse.ModelUsageItem.builder()
                    .model(labelMap.getOrDefault(model, model))
                    .count(count)
                    .build());
        }
        if (modelUsage.isEmpty()) {
            modelUsage.add(DashboardResponse.ModelUsageItem.builder()
                    .model("暂无数据").count(0).build());
        }

        List<com.promptforge.entity.DebugLog> recentLogs = debugLogRepository.findRecent(8);
        List<DashboardResponse.RecentActivityItem> activities = recentLogs.stream().map(log -> {
            String promptName = log.getPromptVersion() != null && log.getPromptVersion().getPrompt() != null
                    ? log.getPromptVersion().getPrompt().getName() : "未知";
            String userName = log.getCreatedBy() != null ? log.getCreatedBy().getUsername() : "未知";
            String time = log.getCreatedAt() != null
                    ? log.getCreatedAt().atZone(ZoneId.of("Asia/Shanghai")).toLocalDateTime().format(FMT)
                    : "";

            return DashboardResponse.RecentActivityItem.builder()
                    .id(log.getId().toString())
                    .type("debug_run")
                    .description("对「" + promptName + "」运行了调试")
                    .timestamp(time)
                    .user(userName)
                    .build();
        }).collect(Collectors.toList());

        return DashboardResponse.builder()
                .stats(stats)
                .modelUsage(modelUsage)
                .recentActivities(activities)
                .build();
    }
}
