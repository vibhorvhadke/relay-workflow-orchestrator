package com.relay.workflow;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.relay.common.ApiException;

import tools.jackson.databind.JsonNode;

@Service
public class WorkflowService {

    private final WorkflowRepository repository;

    public WorkflowService(WorkflowRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Workflow create(JsonNode definition) {
        String id = requiredText(definition, "id");
        String name = requiredText(definition, "name");

        if (repository.existsById(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "workflow_exists",
                    "Workflow '" + id + "' already exists");
        }

        Workflow wf = new Workflow();
        wf.setId(id);
        wf.setName(name);
        wf.setDescription(definition.path("description").asString(null));
        wf.setStatus(Workflow.DRAFT);
        wf.setDefinition(definition.toString());
        return repository.save(wf);
    }

    @Transactional(readOnly = true)
    public List<Workflow> list() {
        return repository.findAll();
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString() || value.asString().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_definition",
                    "Field '" + field + "' is required");
        }
        return value.asString();
    }
}