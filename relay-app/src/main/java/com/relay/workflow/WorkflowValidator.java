package com.relay.workflow;

import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.relay.common.ApiException;

import tools.jackson.databind.JsonNode;

@Component
public class WorkflowValidator {

    private final NodeCatalog catalog;

    public WorkflowValidator(NodeCatalog catalog) {
        this.catalog = catalog;
    }

    public void validate(JsonNode def) {
        // 1. Trigger
        JsonNode trigger = def.path("trigger");
        String triggerType = trigger.path("type").asString("");
        Set<String> triggerRequired = catalog.triggerConfig(triggerType)
                .orElseThrow(() -> fail("invalid_trigger",
                        "Trigger type '" + triggerType + "' is not supported"));
        for (String key : triggerRequired) {
            if (!trigger.hasNonNull(key) || trigger.get(key).asString("").isBlank()) {
                throw fail("missing_trigger_config",
                        "Trigger '" + triggerType + "' requires '" + key + "'");
            }
        }

        // 2. Nodes present, ids unique
        JsonNode nodes = def.path("nodes");
        if (!nodes.isArray() || nodes.isEmpty()) {
            throw fail("no_nodes", "Workflow must have at least one node");
        }
        Set<String> ids = new HashSet<>();
        for (JsonNode n : nodes) {
            String id = n.path("id").asString("");
            if (id.isBlank()) throw fail("missing_node_id", "Every node must have an 'id'");
            if (!ids.add(id)) throw fail("duplicate_node_id", "Node id '" + id + "' is duplicated");
        }

        // 3. Entry
        String entry = def.path("entry").asString("");
        if (!ids.contains(entry)) {
            throw fail("invalid_entry", "Entry '" + entry + "' does not match any node");
        }

        // 4. Each node: type, params, links
        for (JsonNode n : nodes) {
            String id = n.get("id").asString();
            String type = n.path("type").asString("");
            NodeCatalog.NodeSpec spec = catalog.node(type)
                    .orElseThrow(() -> fail("invalid_node_type",
                            "Node '" + id + "' has unknown type '" + type + "'"));

            JsonNode params = n.path("params");
            for (String p : spec.requiredParams()) {
                if (!params.hasNonNull(p)) {
                    throw fail("missing_param", "Node '" + id + "' (" + type + ") is missing required param '" + p + "'");
                }
            }
            for (Map.Entry<String, List<String>> e : spec.enums().entrySet()) {
                JsonNode value = params.get(e.getKey());
                if (value != null && !value.isNull() && !e.getValue().contains(value.asString())) {
                    throw fail("invalid_param_value", "Node '" + id + "' param '" + e.getKey()
                            + "' must be one of " + e.getValue());
                }
            }

            if (spec.branches().isEmpty()) {
                checkLink(n, "next", id, ids, false);
            } else {
                for (String branch : spec.branches()) {
                    checkLink(n, branch, id, ids, true);
                }
            }
        }
    }

    private void checkLink(JsonNode node, String field, String nodeId, Set<String> ids, boolean required) {
        JsonNode target = node.get(field);
        if (target == null || target.isNull()) {
            if (required) {
                throw fail("missing_branch", "Node '" + nodeId + "' must define '" + field + "'");
            }
            return; // null 'next' = end of workflow
        }
        if (!ids.contains(target.asString())) {
            throw fail("unknown_next_node", "Node '" + nodeId + "' " + field
                    + " points to unknown node '" + target.asString() + "'");
        }
    }

    private ApiException fail(String code, String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, message);
    }
}