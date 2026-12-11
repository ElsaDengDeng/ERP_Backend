package com.erp.online.workflow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.workflow.domain.WorkflowHistory;

public interface WorkflowHistoryRepository extends JpaRepository<WorkflowHistory, Long> {

    List<WorkflowHistory> findByWorkflowInstance_IdOrderByExecutedAtAsc(Long workflowInstanceId);
}
