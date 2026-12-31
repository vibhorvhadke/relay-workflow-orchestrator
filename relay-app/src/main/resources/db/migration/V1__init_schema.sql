-- Workflow definitions (draft -> published)
CREATE TABLE workflows (
    id           VARCHAR(100) PRIMARY KEY,
    name         VARCHAR(200) NOT NULL,
    description  TEXT,
    status       VARCHAR(20)  NOT NULL DEFAULT 'draft'
                 CHECK (status IN ('draft', 'published')),
    definition   JSONB        NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- One row per workflow execution
CREATE TABLE runs (
    run_id              VARCHAR(64)  PRIMARY KEY,
    workflow_id         VARCHAR(100) NOT NULL REFERENCES workflows(id),
    definition_snapshot JSONB        NOT NULL,
    status              VARCHAR(30)  NOT NULL
                        CHECK (status IN ('queued', 'running', 'waiting_approval',
                                          'succeeded', 'failed', 'cancelled')),
    trigger_type        VARCHAR(20)  NOT NULL,
    input               JSONB,
    current_node_id     VARCHAR(100),
    steps_executed      INT          NOT NULL DEFAULT 0,
    ai_tokens_used      INT          NOT NULL DEFAULT 0,
    error               TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    started_at          TIMESTAMPTZ,
    finished_at         TIMESTAMPTZ
);
CREATE INDEX idx_runs_workflow ON runs(workflow_id);

-- One row per node execution (the run trace)
CREATE TABLE steps (
    id                 BIGSERIAL    PRIMARY KEY,
    run_id             VARCHAR(64)  NOT NULL REFERENCES runs(run_id),
    node_id            VARCHAR(100) NOT NULL,
    node_type          VARCHAR(50)  NOT NULL,
    sequence           INT          NOT NULL,
    status             VARCHAR(30)  NOT NULL,
    attempt            INT          NOT NULL DEFAULT 1,
    resolved_input     JSONB,
    output             JSONB,
    error              TEXT,
    tokens_prompt      INT,
    tokens_completion  INT,
    idempotency_key    VARCHAR(200),
    started_at         TIMESTAMPTZ,
    duration_ms        BIGINT,
    UNIQUE (run_id, sequence)
);

-- Human approval records
CREATE TABLE approvals (
    id          VARCHAR(64)  PRIMARY KEY,
    run_id      VARCHAR(64)  NOT NULL REFERENCES runs(run_id),
    node_id     VARCHAR(100) NOT NULL,
    message     TEXT,
    status      VARCHAR(20)  NOT NULL DEFAULT 'pending'
                CHECK (status IN ('pending', 'approved', 'rejected')),
    decided_by  VARCHAR(100),
    decided_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_approvals_run_node ON approvals(run_id, node_id);

-- Durable job queue for the worker
CREATE TABLE jobs (
    id            BIGSERIAL    PRIMARY KEY,
    run_id        VARCHAR(64)  NOT NULL REFERENCES runs(run_id),
    status        VARCHAR(20)  NOT NULL DEFAULT 'pending'
                  CHECK (status IN ('pending', 'running', 'done')),
    available_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    locked_by     VARCHAR(100),
    locked_until  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_jobs_pick ON jobs(status, available_at);