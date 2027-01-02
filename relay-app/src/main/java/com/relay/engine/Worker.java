package com.relay.engine;

import java.net.InetAddress;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.relay.queue.JobQueue;

@Component
@ConditionalOnProperty(name = "relay.worker.enabled", havingValue = "true")
public class Worker {

    private static final Logger log = LoggerFactory.getLogger(Worker.class);

    private final JobQueue queue;
    private final RunEngine engine;
    private final String workerId;

    public Worker(JobQueue queue, RunEngine engine) throws Exception {
        this.queue = queue;
        this.engine = engine;
        this.workerId = InetAddress.getLocalHost().getHostName() + "-" + UUID.randomUUID().toString().substring(0, 8);
        log.info("Worker started with id {}", workerId);
    }

    /** Drains all due jobs, then sleeps for the poll interval. */
    @Scheduled(fixedDelayString = "${relay.worker.poll-interval-ms}")
    public void poll() {
        while (true) {
            var claimed = queue.claim(workerId);
            if (claimed.isEmpty()) return;

            var job = claimed.get();
            try {
                engine.advance(job, workerId);
            } catch (LeaseLostException e) {
                log.warn("{}: discarded result", e.getMessage());
            } catch (Exception e) {
                // Job stays 'running'; its lease expires and it is retried automatically.
                log.error("Job {} for run {} failed; will be retried after lease expiry",
                        job.jobId(), job.runId(), e);
            }
        }
    }
}