package com.erp.online.processinginstruction.application;

import com.erp.online.master.domain.Factory;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionListPageResponse;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionListResponse;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionResponse;
import com.erp.online.processinginstruction.domain.ProcessingInstruction;
import com.erp.online.processinginstruction.domain.ProcessingInstructionDetail;
import com.erp.online.processinginstruction.domain.ProcessingInstructionDomainService;
import com.erp.online.processinginstruction.repository.ProcessingInstructionRepository;
import com.erp.online.purchaseorder.domain.PurchaseOrder;
import com.erp.online.purchaseorder.domain.PurchaseOrderDetail;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.shared.BusinessTypes;
import com.erp.online.workflow.application.WorkflowEngine;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProcessingInstructionService {

    private final ProcessingInstructionRepository repository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ProcessingInstructionDomainService domainService;
    private final ObjectProvider<WorkflowEngine> workflowEngineProvider;
    
    @PersistenceContext
    private EntityManager entityManager;

    public ProcessingInstructionService(
        ProcessingInstructionRepository repository,
        PurchaseOrderRepository purchaseOrderRepository,
        ProcessingInstructionDomainService domainService,
         ObjectProvider<WorkflowEngine> workflowEngineProvider
    ) {
        this.repository = repository;
        this.purchaseOrderRepository =
            purchaseOrderRepository;
        this.domainService = domainService;
        this.workflowEngineProvider = workflowEngineProvider;
    }

    @Transactional
    public ProcessingInstructionResponse create(
        ProcessingInstructionRequest request,
        String userId
    ) {
        if (repository.existsByInstructionNo(
            request.instructionNo()
        )) {
            throw new IllegalArgumentException(
                "加工指示番号は既に存在します。"
            );
        }

        PurchaseOrder purchaseOrder =
            purchaseOrderRepository
                .findWithDetailsById(
                    request.purchaseOrderId()
                )
                .orElseThrow(
                    () -> new IllegalArgumentException(
                        "PurchaseOrderが存在しません。"
                    )
                );

        domainService.validatePurchaseOrder(
            purchaseOrder
        );

        domainService.validatePlannedPeriod(
            request.plannedStartDate(),
            request.plannedEndDate()
        );

        Factory factory =
            entityManager.getReference(
                Factory.class,
                request.factoryId()
            );

        ProcessingInstruction instruction =
            new ProcessingInstruction(
                request.instructionNo(),
                purchaseOrder,
                factory,
                request.instructionDate(),
                request.plannedStartDate(),
                request.plannedEndDate(),
                request.remarks(),
                userId
            );

        Map<Long, PurchaseOrderDetail> detailMap =
            purchaseOrder.getDetails()
                .stream()
                .collect(
                    Collectors.toMap(
                        PurchaseOrderDetail::getId,
                        Function.identity()
                    )
                );

        HashSet<Integer> lineNos =
            new HashSet<>();

        for (ProcessingInstructionRequest.Detail requestDetail
            : request.details()) {

            domainService.validateLineNo(
                lineNos,
                requestDetail.lineNo()
            );

            PurchaseOrderDetail poDetail =
                detailMap.get(
                    requestDetail.purchaseOrderDetailId()
                );

            if (poDetail == null) {
                throw new IllegalArgumentException(
                    "PurchaseOrderDetailが"
                    + "対象PurchaseOrderに存在しません: "
                    + requestDetail.purchaseOrderDetailId()
                );
            }

            domainService.validateDetail(
                purchaseOrder,
                poDetail
            );

            ProcessingInstructionDetail detail =
                new ProcessingInstructionDetail(
                    requestDetail.lineNo(),
                    poDetail,
                    requestDetail.processCode(),
                    requestDetail.instructionQuantity(),
                    requestDetail.unitCode(),
                    requestDetail.specification(),
                    userId
                );

            instruction.addDetail(detail);
        }

        ProcessingInstruction saved =
            repository.save(instruction);

        workflowEngineProvider.getObject().startWorkflow(BusinessTypes.PROCESSING_INSTRUCTION, saved.getId());
        
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ProcessingInstructionResponse findById(
        Long id
    ) {
        ProcessingInstruction entity =
            repository
                .findWithDetailsById(id)
                .orElseThrow(
                    () -> new IllegalArgumentException(
                        "ProcessingInstructionが存在しません: "
                        + id
                    )
                );

        return toResponse(entity);
    }

    private ProcessingInstructionResponse toResponse(
        ProcessingInstruction entity
    ) {
        List<ProcessingInstructionResponse.Detail> details =
            entity.getDetails()
                .stream()
                .map(detail ->
                    new ProcessingInstructionResponse.Detail(
                        detail.getId(),
                        detail.getLineNo(),
                        detail.getPurchaseOrderDetail().getId(),
                        detail.getProcessCode(),
                        detail.getInstructionQuantity(),
                        detail.getUnitCode(),
                        detail.getSpecification()
                    )
                )
                .toList();

        return new ProcessingInstructionResponse(
            entity.getId(),
            entity.getInstructionNo(),
            entity.getPurchaseOrder().getId(),
            entity.getFactory().getId(),
            entity.getInstructionDate(),
            entity.getPlannedStartDate(),
            entity.getPlannedEndDate(),
            entity.getStatus().name(),
            entity.getRemarks(),
            details
        );
    }

    @Transactional(readOnly = true)
    public Page<ProcessingInstructionListResponse> findAll(
        Pageable pageable
    ) {
        return repository.findList(pageable)
        .map(row -> new ProcessingInstructionListResponse(
            row.processingInstructionId(),
            row.instructionNo(),
            row.purchaseOrderId(),
            row.factoryId(),
            row.instructionDate(),
            row.plannedStartDate(),
            row.plannedEndDate(),
            row.status().name()
        ));
    }
}
