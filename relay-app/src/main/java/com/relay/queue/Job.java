package com.relay.queue;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "jobs")
public class Job {

    public static final String PENDING = "pending";
    public static final String RUNNING = "running";
    public static final String DONE = "done";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false)
    private String runId;

    @Column(nullable = false)
    private String status = PENDING;

    @Column(name = "available_at", nullable = false)
    private Instant availableAt;

    @Column(name = "locked_by")
    private String lockedBy;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        if (availableAt == null) availableAt = createdAt;
    }

    public static Job forRun(String runId) {
        Job job = new Job();
        job.runId = runId;
        return job;
    }

    public Long getId() { return id; }
    public String getRunId() { return runId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getAvailableAt() { return availableAt; }
    public void setAvailableAt(Instant availableAt) { this.availableAt = availableAt; }
    public String getLockedBy() { return lockedBy; }
    public void setLockedBy(String lockedBy) { this.lockedBy = lockedBy; }
    public Instant getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(Instant lockedUntil) { this.lockedUntil = lockedUntil; }
}