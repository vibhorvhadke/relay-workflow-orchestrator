package com.relay.queue;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JobQueue {

    public record ClaimedJob(long jobId, String runId) {}

    private final JdbcClient jdbc;
    private final int leaseSeconds;

    public JobQueue(JdbcClient jdbc, @Value("${relay.worker.lease-seconds}") int leaseSeconds) {
        this.jdbc = jdbc;
        this.leaseSeconds = leaseSeconds;
    }

    /**
     * Atomically claims one job: either pending and due, or running with an EXPIRED lease
     * (its worker crashed). SKIP LOCKED means concurrent workers never claim the same job.
     */
    @Transactional
    public Optional<ClaimedJob> claim(String workerId) {
        return jdbc.sql("""
                UPDATE jobs
                   SET status = 'running',
                       locked_by = :worker,
                       locked_until = now() + make_interval(secs => :lease)
                 WHERE id = (
                       SELECT id FROM jobs
                        WHERE (status = 'pending' AND available_at <= now())
                           OR (status = 'running' AND locked_until < now())
                        ORDER BY available_at
                        LIMIT 1
                        FOR UPDATE SKIP LOCKED)
                RETURNING id, run_id
                """)
                .param("worker", workerId)
                .param("lease", leaseSeconds)
                .query((rs, i) -> new ClaimedJob(rs.getLong("id"), rs.getString("run_id")))
                .optional();
    }

    /** Marks the job done ONLY if this worker still holds it. Returns false if the lease was lost. */
    public boolean complete(long jobId, String workerId) {
        int updated = jdbc.sql("""
                UPDATE jobs SET status = 'done', locked_by = NULL, locked_until = NULL
                 WHERE id = :id AND locked_by = :worker AND status = 'running'
                """)
                .param("id", jobId)
                .param("worker", workerId)
                .update();
        return updated == 1;
    }

    /** Queues the next step of a run, optionally in the future (used by delay nodes). */
    public void enqueue(String runId, long delaySeconds) {
        jdbc.sql("""
                INSERT INTO jobs (run_id, status, available_at)
                VALUES (:runId, 'pending', now() + make_interval(secs => :delay))
                """)
                .param("runId", runId)
                .param("delay", delaySeconds)
                .update();
    }
}