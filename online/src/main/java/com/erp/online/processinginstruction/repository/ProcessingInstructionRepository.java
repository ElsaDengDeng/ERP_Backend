package com.erp.online.processinginstruction.repository;

import com.erp.online.processinginstruction.application.dto.ProcessingInstructionListResponse;
import com.erp.online.processinginstruction.domain.ProcessingInstruction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface ProcessingInstructionRepository
    extends JpaRepository<ProcessingInstruction, Long> {

    boolean existsByInstructionNo(String instructionNo);

    @EntityGraph(attributePaths = {
        "purchaseOrder",
        "factory",
        "details",
        "details.purchaseOrderDetail"
    })
    Optional<ProcessingInstruction> findWithDetailsById(Long id);

    @Query("SELECT COALESCE(SUM(d.instructionQuantity), 0) " +
        "FROM ProcessingInstructionDetail d " +
        "WHERE d.processingInstruction.purchaseOrder.project.id = :projectId")
    BigDecimal sumQuantityByProjectId(@Param("projectId") Long projectId);


    @Query (value = """
        select new com.erp.online.processinginstruction.repository.ProcessingInstructionListQueryRow(
            pi.id,
            pi.instructionNo,
            pi.purchaseOrder.id,
            pi.factory.id,
            pi.instructionDate,
            pi.plannedStartDate,
            pi.plannedEndDate,
            pi.status
        )
        from ProcessingInstruction pi
         """,
        countQuery = """
        select count(pi) 
        from ProcessingInstruction pi
        """)
    Page<ProcessingInstructionListQueryRow> findList(Pageable pageable);
}
