package com.promptforge.repository;

import com.promptforge.entity.Prompt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PromptRepository extends JpaRepository<Prompt, UUID> {

    List<Prompt> findAllByProjectIdOrderByUpdatedAtDesc(UUID projectId);

    List<Prompt> findByProjectIdAndCategory(UUID projectId, String category);

    List<Prompt> findByProjectIdAndEnvironment(UUID projectId, Prompt.Environment environment);

    long countByProjectId(UUID projectId);

    long count();
}
