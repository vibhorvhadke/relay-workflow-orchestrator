package com.relay.run;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
public class RunController {

    private final RunService service;
    private final ObjectMapper mapper;

    public RunController(RunService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public record TriggerRequest(JsonNode input) {}
    public record TriggerResponse(String runId) {}

    public record StepView(String nodeId, String type, String status, int attempt,
                           JsonNode input, JsonNode output, String error,
                           Integer tokensPrompt, Integer tokensCompletion,
                           String idempotencyKey, Instant startedAt, Long durationMs) {}

    public record RunView(String runId, String workflowId, String status, String triggerType,
                          JsonNode input, String currentNodeId, int stepsExecuted, int aiTokensUsed,
                          String error, Instant createdAt, Instant startedAt, Instant finishedAt,
                          List<StepView> steps) {}

    @PostMapping("/workflows/{workflowId}/trigger")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TriggerResponse trigger(@PathVariable String workflowId,
                                   @RequestBody(required = false) TriggerRequest request) {
        JsonNode input = request == null ? null : request.input();
        return new TriggerResponse(service.triggerManual(workflowId, input).getRunId());
    }

    @GetMapping("/runs/{runId}")
    public RunView get(@PathVariable String runId) {
        Run r = service.getRun(runId);
        List<StepView> steps = service.getSteps(runId).stream().map(s -> new StepView(
                s.getNodeId(), s.getNodeType(), s.getStatus(), s.getAttempt(),
                json(s.getResolvedInput()), json(s.getOutput()), s.getError(),
                s.getTokensPrompt(), s.getTokensCompletion(), s.getIdempotencyKey(),
                s.getStartedAt(), s.getDurationMs())).toList();

        return new RunView(r.getRunId(), r.getWorkflowId(), r.getStatus(), r.getTriggerType(),
                json(r.getInput()), r.getCurrentNodeId(), r.getStepsExecuted(), r.getAiTokensUsed(),
                r.getError(), r.getCreatedAt(), r.getStartedAt(), r.getFinishedAt(), steps);
    }

    private JsonNode json(String raw) {
        return raw == null ? null : mapper.readTree(raw);
    }
}