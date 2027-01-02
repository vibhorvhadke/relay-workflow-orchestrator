package com.relay.engine;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.relay.queue.JobQueue;
import com.relay.queue.JobQueue.ClaimedJob;
import com.relay.run.Run;
import com.relay.run.RunRepository;

@Component
public class RunEngine {

    private static final Logger log = LoggerFactory.getLogger(RunEngine.class);

    private final RunRepository runs;
    private final JobQueue queue;

    public RunEngine(RunRepository runs, JobQueue queue) {
        this.runs = runs;
        this.queue = queue;
    }

    /** Advances a run by one step. TEMPORARY: marks the run succeeded. Replaced in Step 9. */
    @Transactional
    public void advance(ClaimedJob job, String workerId) {
        Run run = runs.findById(job.runId()).orElseThrow();

        if (isTerminal(run.getStatus())) {
            queue.complete(job.jobId(), workerId);
            return;
        }

        if (run.getStartedAt() == null) run.setStartedAt(Instant.now());
        run.setStatus(Run.SUCCEEDED);          // TEMP
        run.setFinishedAt(Instant.now());      // TEMP

        if (!queue.complete(job.jobId(), workerId)) {
            // Lease lost: another worker owns this job now. Roll back everything we did.
            throw new LeaseLostException(job.jobId());
        }
        log.info("Run {} advanced (stub) by {}", run.getRunId(), workerId);
    }

    static boolean isTerminal(String status) {
        return Run.SUCCEEDED.equals(status) || Run.FAILED.equals(status) || Run.CANCELLED.equals(status);
    }
}