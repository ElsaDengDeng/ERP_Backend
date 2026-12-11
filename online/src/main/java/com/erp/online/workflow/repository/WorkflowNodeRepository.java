package com.erp.online.workflow.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.workflow.domain.WorkflowNode;

public interface WorkflowNodeRepository extends JpaRepository<WorkflowNode, Long> {

    List<WorkflowNode> findByWorkflowDefinition_IdAndInitialNodeTrue(Long workflowDefinitionId);

    Optional<WorkflowNode> findByWorkflowDefinition_IdAndNodeCode(Long workflowDefinitionId, String nodeCode);

    List<WorkflowNode> findByWorkflowDefinition_IdOrderByDisplayOrderAsc(Long workflowDefinitionId);

}
