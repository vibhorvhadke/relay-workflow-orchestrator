package com.relay.workflow;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/workflows")
public class WorkflowController {

    private final WorkflowService service;

    public WorkflowController(WorkflowService service) {
        this.service = service;
    }

    public record WorkflowSummary(String id, String name, String status,
                                  Instant createdAt, Instant updatedAt) {
        static WorkflowSummary from(Workflow wf) {
            return new WorkflowSummary(wf.getId(), wf.getName(), wf.getStatus(),
                    wf.getCreatedAt(), wf.getUpdatedAt());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowSummary create(@RequestBody JsonNode definition) {
        return WorkflowSummary.from(service.create(definition));
    }

    @GetMapping
    public List<WorkflowSummary> list() {
        return service.list().stream().map(WorkflowSummary::from).toList();
    }

    @PostMapping("/{workflowId}/publish")
    public WorkflowSummary publish(@PathVariable String workflowId) {
        return WorkflowSummary.from(service.publish(workflowId));
    }
}