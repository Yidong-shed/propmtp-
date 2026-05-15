package com.promptforge.repository;

import com.promptforge.entity.PromptVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PromptVersionRepository extends JpaRepository<PromptVersion, UUID> {

    List<PromptVersion> findAllByPromptIdOrderByVersionNumberDesc(UUID promptId);

    Optional<PromptVersion> findByPromptIdAndVersionNumber(UUID promptId, Integer versionNumber);

    Optional<PromptVersion> findByPromptIdAndIsCurrentTrue(UUID promptId);

    @Query("SELECT COALESCE(MAX(pv.versionNumber), 0) FROM PromptVersion pv WHERE pv.prompt.id = :promptId")
    Integer findMaxVersionNumberByPromptId(@Param("promptId") UUID promptId);

    @Modifying
    @Query("UPDATE PromptVersion pv SET pv.isCurrent = false WHERE pv.prompt.id = :promptId")
    void clearCurrentVersions(@Param("promptId") UUID promptId);
}
