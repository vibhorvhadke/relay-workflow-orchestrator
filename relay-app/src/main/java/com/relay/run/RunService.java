package com.relay.run;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.relay.common.ApiException;
import com.relay.queue.Job;
import com.relay.queue.JobRepository;
import com.relay.workflow.Workflow;
import com.relay.workflow.WorkflowRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class RunService {

    private final WorkflowRepository workflows;
    private final RunRepository runs;
    private final StepRepository steps;
    private final JobRepository jobs;
    private final ObjectMapper mapper;

    public RunService(WorkflowRepository workflows, RunRepository runs, StepRepository steps,
                      JobRepository jobs, ObjectMapper mapper) {
        this.workflows = workflows;
        this.runs = runs;
        this.steps = steps;
        this.jobs = jobs;
        this.mapper = mapper;
    }

    /** Manual trigger. */
    @Transactional
    public Run triggerManual(String workflowId, JsonNode input) {
        Workflow wf = publishedWorkflow(workflowId);
        return createRun(wf, "manual", input);
    }

    /** Webhook trigger: secret is checked against the workflow's trigger definition. */
    @Transactional
    public Run triggerWebhook(String workflowId, String providedSecret, JsonNode body) {
        Workflow wf = publishedWorkflow(workflowId);
        JsonNode trigger = mapper.readTree(wf.getDefinition()).path("trigger");

        if (!"webhook".equals(trigger.path("type").asString(""))) {
            throw new ApiException(HttpStatus.CONFLICT, "not_a_webhook_workflow",
                    "Workflow '" + workflowId + "' is not webhook-triggered");
        }
        if (providedSecret == null || providedSecret.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "missing_secret",
                    "X-Relay-Secret header is required");
        }
        String expected = trigger.path("secret").asString("");
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                providedSecret.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "invalid_secret", "X-Relay-Secret is invalid");
        }
        return createRun(wf, "webhook", body);
    }

    @Transactional(readOnly = true)
    public Run getRun(String runId) {
        return runs.findById(runId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "run_not_found", "Run '" + runId + "' not found"));
    }

    @Transactional(readOnly = true)
    public List<Step> getSteps(String runId) {
        return steps.findByRunIdOrderBySequence(runId);
    }

    private Workflow publishedWorkflow(String workflowId) {
        Workflow wf = workflows.findById(workflowId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "workflow_not_found",
                        "Workflow '" + workflowId + "' not found"));
        if (!Workflow.PUBLISHED.equals(wf.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "workflow_not_published",
                    "Workflow '" + workflowId + "' must be published before it can be triggered");
        }
        return wf;
    }

    /** Run row + job row in ONE transaction: a run is never created without its job. */
    private Run createRun(Workflow wf, String triggerType, JsonNode input) {
        JsonNode definition = mapper.readTree(wf.getDefinition());

        Run run = new Run();
        run.setRunId("run_" + UUID.randomUUID().toString().replace("-", ""));
        run.setWorkflowId(wf.getId());
        run.setDefinitionSnapshot(wf.getDefinition());   // frozen copy for this run
        run.setStatus(Run.QUEUED);
        run.setTriggerType(triggerType);
        run.setInput(input == null || input.isNull() ? "{}" : input.toString());
        run.setCurrentNodeId(definition.path("entry").asString());
        runs.save(run);

        jobs.save(Job.forRun(run.getRunId()));
        return run;
    }
}