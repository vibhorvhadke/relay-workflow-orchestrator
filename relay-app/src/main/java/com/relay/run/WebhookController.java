package com.relay.run;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

@RestController
public class WebhookController {

    private final RunService service;

    public WebhookController(RunService service) {
        this.service = service;
    }

    @PostMapping("/hooks/{workflowId}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RunController.TriggerResponse hook(@PathVariable String workflowId,
                                              @RequestHeader(value = "X-Relay-Secret", required = false) String secret,
                                              @RequestBody(required = false) JsonNode body) {
        return new RunController.TriggerResponse(
                service.triggerWebhook(workflowId, secret, body).getRunId());
    }
}