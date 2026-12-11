package com.erp.online.workflow.repository;

import com.erp.online.workflow.domain.WorkflowInstance;

import jakarta.persistence.LockModeType;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, Long> {

    @EntityGraph(attributePaths = { "workflowDefinition", "currentNode" })
    Optional<WorkflowInstance> findWithCurrentNodeById(Long id);

    Optional<WorkflowInstance> findByBusinessTypeAndBusinessId(String businessType, Long businessId);

    @EntityGraph(attributePaths = { "workflowDefinition", "currentNode" })
    Optional<WorkflowInstance> findRuntimeByBusinessTypeAndBusinessId(String businessType, Long businessId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                    SELECT instance FROM WorkflowInstance instance
                    WHERE instance.id = :id
            """)
    Optional<WorkflowInstance> findForUpdateById(@Param("id") Long id);
}
