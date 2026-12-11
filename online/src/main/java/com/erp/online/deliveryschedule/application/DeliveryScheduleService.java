package com.erp.online.deliveryschedule.application;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.deliveryschedule.application.dto.DeliveryScheduleListResponse;
import com.erp.online.deliveryschedule.application.dto.DeliveryScheduleRequest;
import com.erp.online.deliveryschedule.application.dto.DeliveryScheduleResponse;
import com.erp.online.deliveryschedule.domain.DeliverySchedule;
import com.erp.online.deliveryschedule.domain.DeliveryScheduleDetail;
import com.erp.online.deliveryschedule.domain.DeliveryScheduleDomainService;
import com.erp.online.deliveryschedule.repository.DeliveryScheduleRepository;
import com.erp.online.processinginstruction.domain.ProcessingInstruction;
import com.erp.online.processinginstruction.domain.ProcessingInstructionDetail;
import com.erp.online.processinginstruction.repository.ProcessingInstructionRepository;
import com.erp.online.shared.BusinessTypes;
import com.erp.online.workflow.application.WorkflowEngine;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class DeliveryScheduleService {
    private final DeliveryScheduleRepository repository;
    private final ProcessingInstructionRepository processingInstructionRepository;
    private final DeliveryScheduleDomainService domainService;
    private final ObjectProvider<WorkflowEngine> workflowEngineProvider;

    @PersistenceContext
    private EntityManager entityManager;

    public DeliveryScheduleService(DeliveryScheduleRepository repository,
            ProcessingInstructionRepository processingInstructionRepository,
            DeliveryScheduleDomainService domainService, ObjectProvider<WorkflowEngine> workflowEngineProvider) {
        this.repository = repository;
        this.processingInstructionRepository = processingInstructionRepository;
        this.domainService = domainService;
        this.workflowEngineProvider = workflowEngineProvider;
    }

    @Transactional
    public DeliveryScheduleResponse create(DeliveryScheduleRequest request, String userId) {
        if (repository.existsByDeliveryScheduleNo(request.scheduleNo())) {
            throw new IllegalArgumentException("製品納品予定は既に存在します。");
        }

        ProcessingInstruction processingInstruction = processingInstructionRepository
                .findWithDetailsById(request.processingInstructionId()).orElseThrow(() -> new IllegalArgumentException(
                        "ProcessingInstructionが存在しません: " + request.processingInstructionId()));

        domainService.validateSource(processingInstruction);

        DeliverySchedule instruction = new DeliverySchedule(request.scheduleNo(), processingInstruction,
                request.scheduleDate(), request.destinationName(), request.destinationAddress(), request.remarks(),
                userId);

        Map<Long, ProcessingInstructionDetail> detailMap = processingInstruction.getDetails().stream()
                .collect(Collectors.toMap(ProcessingInstructionDetail::getId, Function.identity()));

        HashSet<Integer> lineNos = new HashSet<>();

        for (DeliveryScheduleRequest.Detail requestDetail : request.details()) {

            ProcessingInstructionDetail poDetail = detailMap.get(requestDetail.processingInstructionDetailId());

            if (poDetail == null) {
                throw new IllegalArgumentException(
                        "指定されたProcessingInstructionDetailが存在しません: " + requestDetail.processingInstructionDetailId());
            }

            domainService.validateDetail(processingInstruction, poDetail);

            DeliveryScheduleDetail detail = new DeliveryScheduleDetail(requestDetail.lineNo(), poDetail,
                    requestDetail.scheduledQuantity(), requestDetail.unitCode(), requestDetail.detailRemarks(), userId);
            instruction.addDetail(detail);
        }

        DeliverySchedule saved = repository.save(instruction);

        workflowEngineProvider.getObject().startWorkflow(BusinessTypes.DELIVERY_SCHEDULE, saved.getId());

        return toResponse(saved);

    }

    private DeliveryScheduleResponse toResponse(DeliverySchedule entity) {
        List<DeliveryScheduleResponse.Detail> details = entity.getDetails().stream()
                .map(detail -> new DeliveryScheduleResponse.Detail(detail.getId(), detail.getLineNo(),
                        detail.getProcessingInstructionDetail().getId(), detail.getScheduledQuantity(),
                        detail.getUnitCode(), detail.getDetailRemarks()))
                .toList();

        return new DeliveryScheduleResponse(entity.getId(), entity.getDeliveryScheduleNo(),
                entity.getProcessingInstruction().getId(), entity.getScheduleDate(), entity.getDestinationName(),
                entity.getDestinationAddress(), entity.getStatus().name(), entity.getRemarks(), details);
    }

    @Transactional(readOnly = true)
    public DeliveryScheduleResponse findById(Long id) {
        DeliverySchedule entity = repository.findWithDetailsById(id)
                .orElseThrow(() -> new IllegalArgumentException("DeliveryScheduleが存在しません: " + id));
        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public Page<DeliveryScheduleListResponse> findAll(
        Pageable pageable
    ) {
        return repository.findList(pageable)
            .map(row -> new DeliveryScheduleListResponse(
                row.id(),
                row.scheduleNo(),
                row.processingInstructionId(),
                row.scheduleDate(),
                row.destinationName(),
                row.destinationAddress(),
                row.status().name(),
                row.remarks()
            ));
    }
}
