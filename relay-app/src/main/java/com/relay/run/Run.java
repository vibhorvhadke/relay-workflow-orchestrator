package com.relay.run;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;

@Entity
@Table(name = "runs")
public class Run {

    public static final String QUEUED = "queued";
    public static final String RUNNING = "running";
    public static final String WAITING_APPROVAL = "waiting_approval";
    public static final String SUCCEEDED = "succeeded";
    public static final String FAILED = "failed";
    public static final String CANCELLED = "cancelled";

    @Id
    @Column(name = "run_id")
    private String runId;

    @Column(name = "workflow_id", nullable = false)
    private String workflowId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "definition_snapshot", nullable = false, columnDefinition = "jsonb")
    private String definitionSnapshot;

    @Column(nullable = false)
    private String status;

    @Column(name = "trigger_type", nullable = false)
    private String triggerType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String input;

    @Column(name = "current_node_id")
    private String currentNodeId;

    @Column(name = "steps_executed", nullable = false)
    private int stepsExecuted;

    @Column(name = "ai_tokens_used", nullable = false)
    private int aiTokensUsed;

    private String error;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }
    public String getWorkflowId() { return workflowId; }
    public void setWorkflowId(String workflowId) { this.workflowId = workflowId; }
    public String getDefinitionSnapshot() { return definitionSnapshot; }
    public void setDefinitionSnapshot(String definitionSnapshot) { this.definitionSnapshot = definitionSnapshot; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public String getInput() { return input; }
    public void setInput(String input) { this.input = input; }
    public String getCurrentNodeId() { return currentNodeId; }
    public void setCurrentNodeId(String currentNodeId) { this.currentNodeId = currentNodeId; }
    public int getStepsExecuted() { return stepsExecuted; }
    public void setStepsExecuted(int stepsExecuted) { this.stepsExecuted = stepsExecuted; }
    public int getAiTokensUsed() { return aiTokensUsed; }
    public void setAiTokensUsed(int aiTokensUsed) { this.aiTokensUsed = aiTokensUsed; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
}