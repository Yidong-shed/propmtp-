package com.promptforge.repository;

import com.promptforge.entity.DebugLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface DebugLogRepository extends JpaRepository<DebugLog, UUID> {

    List<DebugLog> findAllByPromptVersionIdOrderByCreatedAtDesc(UUID promptVersionId);

    List<DebugLog> findAllByCreatedByIdOrderByCreatedAtDesc(UUID userId);

    void deleteAllByPromptVersionId(UUID promptVersionId);

    long count();

    @Query("SELECT d.model, COUNT(d) FROM DebugLog d GROUP BY d.model ORDER BY COUNT(d) DESC")
    List<Object[]> countByModel();

    @Query(value = "SELECT * FROM debug_logs ORDER BY created_at DESC LIMIT :limit", nativeQuery = true)
    List<DebugLog> findRecent(@Param("limit") int limit);
}
