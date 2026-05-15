-- V1__init_schema.sql
-- PromptForge MySQL 初始化迁移 (MySQL 8.0+)

CREATE TABLE users (
    id            CHAR(36)     NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email         VARCHAR(100),
    avatar_url    VARCHAR(500),
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE projects (
    id          CHAR(36)     NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    owner_id    CHAR(36)     NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_projects_owner (owner_id),
    CONSTRAINT fk_projects_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE project_members (
    project_id  CHAR(36)    NOT NULL,
    user_id     CHAR(36)    NOT NULL,
    role        VARCHAR(10) NOT NULL DEFAULT 'VIEWER',
    joined_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (project_id, user_id),
    CONSTRAINT fk_pm_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_pm_user    FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE prompts (
    id                CHAR(36)     NOT NULL,
    project_id        CHAR(36)     NOT NULL,
    name              VARCHAR(200) NOT NULL,
    description       TEXT,
    category          VARCHAR(50),
    tags              JSON,
    variable_schema   JSON,
    current_version_id CHAR(36),
    default_model     VARCHAR(50)  DEFAULT 'gpt-4o',
    environment       VARCHAR(10)  NOT NULL DEFAULT 'DEV',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_prompts_project (project_id),
    KEY idx_prompts_category (category),
    FULLTEXT KEY idx_prompts_search (name, description),
    CONSTRAINT fk_prompts_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE prompt_versions (
    id             CHAR(36)     NOT NULL,
    prompt_id      CHAR(36)     NOT NULL,
    version_number INT          NOT NULL,
    content        TEXT         NOT NULL,
    changelog      VARCHAR(500),
    created_by     CHAR(36),
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_current     TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_version (prompt_id, version_number),
    KEY idx_versions_prompt (prompt_id),
    CONSTRAINT fk_versions_prompt FOREIGN KEY (prompt_id) REFERENCES prompts(id) ON DELETE CASCADE,
    CONSTRAINT fk_versions_user   FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE debug_logs (
    id                CHAR(36)    NOT NULL,
    prompt_version_id CHAR(36)    NOT NULL,
    model             VARCHAR(50) NOT NULL,
    parameters        JSON,
    input_variables   JSON,
    output            TEXT,
    token_usage       JSON,
    latency_ms        INT,
    created_by        CHAR(36),
    created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_debug_logs_version (prompt_version_id),
    KEY idx_debug_logs_user (created_by),
    CONSTRAINT fk_debug_version FOREIGN KEY (prompt_version_id) REFERENCES prompt_versions(id) ON DELETE CASCADE,
    CONSTRAINT fk_debug_user    FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE evaluation_runs (
    id           CHAR(36)     NOT NULL,
    project_id   CHAR(36)     NOT NULL,
    name         VARCHAR(200) NOT NULL,
    prompt_ids   JSON,
    models       JSON,
    test_cases   JSON,
    status       VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    results      JSON,
    created_by   CHAR(36),
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at DATETIME,
    PRIMARY KEY (id),
    KEY idx_eval_runs_project (project_id),
    CONSTRAINT fk_eval_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_eval_user    FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE review_requests (
    id           CHAR(36)    NOT NULL,
    prompt_id    CHAR(36)    NOT NULL,
    version_id   CHAR(36)    NOT NULL,
    requested_by CHAR(36)    NOT NULL,
    reviewer_id  CHAR(36),
    status       VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    comment      TEXT,
    reviewed_at  DATETIME,
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_review_prompt  FOREIGN KEY (prompt_id)    REFERENCES prompts(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_version FOREIGN KEY (version_id)   REFERENCES prompt_versions(id),
    CONSTRAINT fk_review_req_by  FOREIGN KEY (requested_by) REFERENCES users(id),
    CONSTRAINT fk_review_rev_by  FOREIGN KEY (reviewer_id)  REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refresh_tokens (
    id         CHAR(36)     NOT NULL,
    user_id    CHAR(36)     NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    expires_at DATETIME     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_token_hash (token_hash),
    KEY idx_refresh_token_user (user_id),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
