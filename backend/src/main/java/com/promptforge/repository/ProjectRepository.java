package com.promptforge.repository;

import com.promptforge.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Query("""
        SELECT p FROM Project p
        WHERE p.owner.id = :userId
           OR p.id IN (SELECT pm.project.id FROM ProjectMember pm WHERE pm.user.id = :userId)
        ORDER BY p.updatedAt DESC
    """)
    List<Project> findAllByUserAccess(@Param("userId") UUID userId);

    @Query("SELECT COUNT(p) FROM Project p WHERE p.owner.id = :userId OR p.id IN (SELECT pm.project.id FROM ProjectMember pm WHERE pm.user.id = :userId)")
    long countByUserAccess(@Param("userId") UUID userId);
}
