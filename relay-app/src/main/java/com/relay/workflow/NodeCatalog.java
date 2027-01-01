package com.relay.workflow;

import java.io.File;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class NodeCatalog {

    public record NodeSpec(String type, Set<String> requiredParams,
                           Map<String, List<String>> enums, List<String> branches,
                           boolean sideEffect, boolean requiresApproval) {}

    private final Map<String, NodeSpec> nodes = new HashMap<>();
    private final Map<String, Set<String>> triggers = new HashMap<>();

    public NodeCatalog(ObjectMapper mapper, @Value("${relay.catalog-path}") String path) {
        JsonNode root = mapper.readTree(resolve(path));

        for (JsonNode n : root.path("nodes")) {
            Set<String> required = new HashSet<>();
            Map<String, List<String>> enums = new HashMap<>();
            for (Map.Entry<String, JsonNode> p : n.path("params").properties()) {
                if (p.getValue().path("required").asBoolean(false)) required.add(p.getKey());
                if (p.getValue().has("enum")) {
                    List<String> values = new ArrayList<>();
                    p.getValue().get("enum").forEach(v -> values.add(v.asString()));
                    enums.put(p.getKey(), values);
                }
            }
            List<String> branches = new ArrayList<>();
            n.path("branches").forEach(b -> branches.add(b.asString()));

            String type = n.get("type").asString();
            nodes.put(type, new NodeSpec(type, required, enums, branches,
                    n.path("side_effect").asBoolean(false),
                    n.path("requires_approval").asBoolean(false)));
        }

        for (JsonNode t : root.path("triggers")) {
            Set<String> required = new HashSet<>();
            for (Map.Entry<String, JsonNode> c : t.path("config").properties()) {
                if (c.getValue().path("required").asBoolean(false)) required.add(c.getKey());
            }
            triggers.put(t.get("type").asString(), required);
        }
    }

    public Optional<NodeSpec> node(String type) { return Optional.ofNullable(nodes.get(type)); }
    public Optional<Set<String>> triggerConfig(String type) { return Optional.ofNullable(triggers.get(type)); }

    private static File resolve(String configured) {
        for (String candidate : List.of(configured, "data/node_catalog.json", "../data/node_catalog.json")) {
            File f = new File(candidate);
            if (f.isFile()) return f;
        }
        throw new IllegalStateException("node_catalog.json not found. Tried: " + configured
                + ", data/node_catalog.json, ../data/node_catalog.json (working dir: "
                + new File(".").getAbsolutePath() + ")");
    }
}