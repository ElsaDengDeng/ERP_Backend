package com.erp.online.workflow.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.workflow.domain.WorkflowDefinition;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, Long> {
    Optional<WorkflowDefinition> findFirstByBusinessTypeAndActiveTrueOrderByVersionNoDesc(String businessType);

    Optional<WorkflowDefinition> findByCodeAndVersionNo(String code, Integer versionNo);
}
