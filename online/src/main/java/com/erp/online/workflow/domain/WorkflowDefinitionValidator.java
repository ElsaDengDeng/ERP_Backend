package com.erp.online.workflow.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.erp.online.workflow.repository.WorkflowActionRepository;
import com.erp.online.workflow.repository.WorkflowNodeRepository;
import com.erp.online.workflow.repository.WorkflowTransitionRepository;

@Component
public class WorkflowDefinitionValidator {
    private final WorkflowNodeRepository nodeRepository;
    private final WorkflowTransitionRepository transitionRepository;
    private final WorkflowActionRepository actionRepository;

    public WorkflowDefinitionValidator(
            WorkflowNodeRepository nodeRepository,
            WorkflowTransitionRepository transitionRepository,
            WorkflowActionRepository actionRepository) {
        this.nodeRepository = nodeRepository;
        this.transitionRepository = transitionRepository;
        this.actionRepository = actionRepository;
    }

    public void validate(WorkflowDefinition definition) {
        Long definitionId = definition.getId();

        List<WorkflowNode> nodes = nodeRepository.findByWorkflowDefinition_IdOrderByDisplayOrderAsc(definitionId);

        List<WorkflowTransition> transitions = transitionRepository.findByWorkflowDefinition_Id(definitionId);

        List<WorkflowAction> actions = actionRepository.findByWorkflowDefinition_Id(definitionId);

        validateInitialNode(nodes);
        validateTerminalNode(nodes);

        validateTransitions(definitionId, transitions);
        validateTerminalTransitions(nodes, transitions);
        validateActions(definitionId, actions);
    }

    private void validateInitialNode(List<WorkflowNode> nodes) {
        long count = nodes.stream()
                .filter(WorkflowNode::isInitialNode)
                .count();
        if (count != 1) {
            throw new InvalidWorkflowDefinitionException("InitialNodeは必ず1件必要です。"
                    + " count=" + count);
        }
    }

    private void validateTerminalNode(List<WorkflowNode> nodes) {
        boolean exists = nodes.stream()
                .anyMatch(WorkflowNode::isTerminalNode);
        if (!exists) {
            throw new InvalidWorkflowDefinitionException("TerminalNodeが存在しません。");
        }
    }

    private void validateTransitions(Long definitionId, List<WorkflowTransition> transitions) {
        Set<String> transitionCodes = new HashSet<>();

        for (WorkflowTransition transition : transitions) {
            if (!definitionId.equals(transition.getFromNode().getWorkflowDefinition().getId())) {
                throw new InvalidWorkflowDefinitionException("\"FromNodeが別WorkflowDefinitionです。");
            }

            if (!definitionId.equals(transition.getToNode().getWorkflowDefinition().getId())) {
                throw new InvalidWorkflowDefinitionException("ToNodeが別WorkflowDefinitionです。");
            }

            if (!transitionCodes.add(transition.getTransitionCode())) {
                throw new InvalidWorkflowDefinitionException(
                        "TransitionCodeが重複しています: " + transition.getTransitionCode());
            }
        }
    }

    private void validateTerminalTransitions(List<WorkflowNode> nodes, List<WorkflowTransition> transitions) {
        Set<Long> terminalNodeIds = nodes.stream()
                .filter(WorkflowNode::isTerminalNode)
                .map(WorkflowNode::getId)
                .collect(java.util.stream.Collectors.toSet());

        boolean invalid = transitions.stream()
                .anyMatch(transition -> terminalNodeIds.contains(transition.getFromNode().getId()));

        if (invalid) {
            throw new InvalidWorkflowDefinitionException("TerminalNodeからTransitionを定義することはできません。");
        }
    }

    private void validateActions(
            Long definitionId,
            List<WorkflowAction> actions) {

        for (WorkflowAction action : actions) {

            if (action.getTransition() != null
                    && !definitionId.equals(
                            action
                                    .getTransition()
                                    .getWorkflowDefinition()
                                    .getId())) {

                throw new InvalidWorkflowDefinitionException(
                        "WorkflowActionのTransitionが"
                                + "別WorkflowDefinitionです。");
            }

            if (action.getWorkflowNode() != null
                    && !definitionId.equals(
                            action
                                    .getWorkflowNode()
                                    .getWorkflowDefinition()
                                    .getId())) {

                throw new InvalidWorkflowDefinitionException(
                        "WorkflowActionのNodeが"
                                + "別WorkflowDefinitionです。");
            }
        }
    }
}
