package com.erp.online.workflow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.workflow.domain.WorkflowInstance;
import com.erp.online.workflow.domain.WorkflowTransition;


public interface WorkflowTransitionRepository extends JpaRepository<WorkflowTransition, Long> {
    @EntityGraph (attributePaths = {"workflowDefinition", "fromNode", "toNode"})
    List<WorkflowTransition> findByWorkflowDefinition_Id(Long workflowDefinitionId);


    @EntityGraph(attributePaths = {
        "fromNode",
        "toNode"
    })
    Optional<WorkflowTransition>
        findByWorkflowDefinition_IdAndFromNode_IdAndTransitionCodeAndActiveTrue(
            Long workflowDefinitionId,
            Long fromNodeId,
            String transitionCode
        );

    @EntityGraph(attributePaths = {
        "fromNode",
        "toNode"
    })
    List<WorkflowTransition>
        findByWorkflowDefinition_IdAndFromNode_IdAndActiveTrueOrderByPriorityAsc(
            Long workflowDefinitionId,
            Long fromNodeId
        );
}
