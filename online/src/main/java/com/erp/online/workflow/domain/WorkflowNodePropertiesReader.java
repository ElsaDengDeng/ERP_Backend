package com.erp.online.workflow.domain;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
@Component
public class WorkflowNodePropertiesReader {
    private final ObjectMapper objectMapper;

    public WorkflowNodePropertiesReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean isAutoAdvance(WorkflowNode node) {
        String properties = node.getProperties();

        if (properties == null || properties.isBlank()) {
            return false;
        }

        try {
            JsonNode json = objectMapper.readTree(properties);

            return json.path("autoAdvance").asBoolean(false);
        } catch (Exception ex) {
            throw new IllegalStateException("WorkflowNode Propertiesが不正です。" + " Node=" + node.getNodeCode(), ex);
        }

    }
}
