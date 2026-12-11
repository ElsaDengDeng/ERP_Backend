package com.erp.online.workflow.application;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.erp.online.workflow.action.WorkflowActionHandlerRegistry;
import com.erp.online.workflow.domain.WorkflowDefinition;
import com.erp.online.workflow.domain.WorkflowDefinitionValidator;
import com.erp.online.workflow.repository.WorkflowDefinitionRepository;
import com.erp.online.workflow.repository.WorkflowMetadataWriter;

/** Provision the whole document workflow inside the business transaction. */
@Service
public class WorkflowMetadataService {
    private static final Logger log = LoggerFactory.getLogger(WorkflowMetadataService.class);
    private final WorkflowDefinitionRepository definitions;
    private final WorkflowTemplateCatalog catalog;
    private final WorkflowMetadataWriter writer;
    private final WorkflowActionHandlerRegistry handlers;
    private final WorkflowDefinitionValidator validator;

    public WorkflowMetadataService(WorkflowDefinitionRepository definitions,
            WorkflowTemplateCatalog catalog, WorkflowMetadataWriter writer,
            WorkflowActionHandlerRegistry handlers, WorkflowDefinitionValidator validator) {
        this.definitions = definitions;
        this.catalog = catalog;
        this.writer = writer;
        this.handlers = handlers;
        this.validator = validator;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public WorkflowDefinition ensureDefinition(String businessType) {
        writer.lockBusinessType(businessType);
        var existing = definitions.findFirstByBusinessTypeAndActiveTrueOrderByVersionNoDesc(businessType);
        if (existing.isPresent()) {
            validator.validate(existing.get());
            return existing.get();
        }
        var template = catalog.require(businessType);
        if (definitions.findByCodeAndVersionNo(template.workflowCode(), template.version()).isPresent()) {
            throw new IllegalStateException("同じコード・バージョンの無効なWorkflow定義があります: "
                    + template.workflowCode() + "/" + template.version());
        }
        var definitionColumns = writer.columns("F_WorkflowDefinition");
        var definitionValues = values("WorkflowDefinition_WorkflowCode", template.workflowCode(),
                "WorkflowDefinition_WorkflowName", template.name(),
                "WorkflowDefinition_BusinessType", businessType,
                "WorkflowDefinition_VersionNo", template.version(), "WorkflowDefinition_Active", true);
        writer.aliases(definitionValues, definitionColumns, template.name(),
                "WorkflowDefinition_Description", "LayoutDefinition_Description");
        long definitionId = writer.insert("F_WorkflowDefinition", "WorkflowDefinition_ID", definitionValues);

        var nodeColumns = writer.columns("F_WorkflowNode");
        var nodeIds = new HashMap<String, Long>();
        for (var node : template.nodes()) {
            var data = values("WorkflowDefinition_ID", definitionId,
                    "WorkflowNode_InitialNode", node.initial(), "WorkflowNode_TerminalNode", node.terminal(),
                    "WorkflowNode_DisplayOrder", node.displayOrder(),
                    "WorkflowNode_Properties", "{\"autoAdvance\":false}");
            writer.aliases(data, nodeColumns, node.code(), "WorkflowNode_Code", "WorkflowNode_NodeCode");
            writer.aliases(data, nodeColumns, node.name(), "WorkflowNode_Name", "WorkflowNode_NodeName");
            writer.aliases(data, nodeColumns, node.terminal() ? "END" : "STATE",
                    "WorkflowNode_Type", "WorkflowNode_NodeType");
            nodeIds.put(node.code(), writer.insert("F_WorkflowNode", "WorkflowNode_ID", data));
        }
        var transitionColumns = writer.columns("F_WorkflowTransition");
        var actionColumns = writer.columns("F_WorkflowAction");
        for (var edge : template.transitions()) {
            boolean executable = handlers.contains(edge.handlerKey());
            var transition = values("WorkflowDefinition_ID", definitionId,
                    "WorkflowTransition_Code", edge.code(),
                    "WorkflowTransition_FromNodeId", nodeIds.get(edge.from()),
                    "WorkflowTransition_ToNodeId", nodeIds.get(edge.to()),
                    "WorkflowTransition_TransitionName", edge.name(),
                    "WorkflowTransition_ConditionExpression", null,
                    "WorkflowTransition_Active", executable);
            writer.aliases(transition, transitionColumns, 100, "Priority", "WorkflowTransition_Priority");
            long transitionId = writer.insert("F_WorkflowTransition", "WorkflowTransition_ID", transition);
            var action = values("WorkflowDefinition_ID", definitionId,
                    "WorkflowTransition_ID", transitionId, "WorkflowNode_ID", null,
                    "WorkflowAction_TriggerType", "BEFORE_TRANSITION", "WorkflowAction_ExecutionOrder", 10,
                    "WorkflowAction_HandlerKey", edge.handlerKey(),
                    "WorkflowAction_Parameters", "{}", "WorkflowAction_Active", executable);
            writer.aliases(action, actionColumns, edge.code(), "WorkflowAction_Code", "WorkflowAction_ActionCode");
            writer.aliases(action, actionColumns, "APPLICATION_SERVICE", "WorkflowAction_Type", "WorkflowAction_ActionType");
            writer.insert("F_WorkflowAction", "WorkflowAction_ID", action);
            if (!executable) {
                log.warn("Workflow遷移を未実装Handlerのため無効登録しました businessType={} transition={} handlerKey={}",
                        businessType, edge.code(), edge.handlerKey());
            }
        }
        WorkflowDefinition definition = definitions.findById(definitionId).orElseThrow();
        validator.validate(definition);
        return definition;
    }

    private static Map<String, Object> values(Object... pairs) {
        var values = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) values.put((String) pairs[i], pairs[i + 1]);
        return values;
    }
}
