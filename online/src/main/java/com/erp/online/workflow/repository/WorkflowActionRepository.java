package com.erp.online.workflow.repository;

import com.erp.online.workflow.domain.WorkflowAction;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowActionRepository extends JpaRepository<WorkflowAction, Long> {
    List<WorkflowAction> findByTransition_IdAndActiveTrueOrderByExecutionOrderAsc(Long transitionId);

    @EntityGraph(attributePaths = {
            "workflowDefinition",
            "transition",
            "node"
    })
    List<WorkflowAction> findByWorkflowDefinition_Id(Long workflowDefinitionId);
}
