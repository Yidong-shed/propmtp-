package com.promptforge.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "debug_logs")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class DebugLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(columnDefinition = "CHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prompt_version_id", nullable = false, columnDefinition = "CHAR(36)")
    private PromptVersion promptVersion;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(columnDefinition = "JSON")
    private String parameters;

    @Column(name = "input_variables", columnDefinition = "JSON")
    private String inputVariables;

    @Column(columnDefinition = "TEXT")
    private String output;

    @Column(name = "token_usage", columnDefinition = "JSON")
    private String tokenUsage;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", columnDefinition = "CHAR(36)")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
