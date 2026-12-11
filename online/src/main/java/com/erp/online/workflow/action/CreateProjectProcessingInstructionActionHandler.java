package com.erp.online.workflow.action;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.erp.online.processinginstruction.application.ProcessingInstructionService;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;
import com.erp.online.purchaseorder.domain.PurchaseOrder;
import com.erp.online.purchaseorder.domain.PurchaseOrderStatus;
import com.erp.online.shared.exception.ApiBusinessException;
import com.erp.online.workflow.domain.WorkflowAction;
import com.erp.online.workflow.domain.WorkflowExecutionContext;
import com.erp.online.workflow.domain.WorkflowInstance;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import tools.jackson.databind.ObjectMapper;

@Component
public class CreateProjectProcessingInstructionActionHandler implements WorkflowActionHandler {
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final EntityManager entityManager;
    private final ProcessingInstructionService service;

    public CreateProjectProcessingInstructionActionHandler(ObjectMapper objectMapper, Validator validator,
            EntityManager entityManager, ProcessingInstructionService processingInstructionService) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.entityManager = entityManager;
        this.service = processingInstructionService;
    }

    @Override 
    public String handlerKey() {
        return "CREATE_PROJECT_PROCESSING_INSTRUCTION";
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void execute(WorkflowAction action, WorkflowExecutionContext context) {
        if (!"PROJECT".equals(context.businessType())) {
            throw new IllegalArgumentException("案件単位のWorkflowが必要です。");
        }

        Object payload = context.get("processingInstructionRequest");

        if (payload == null) {
            throw new IllegalArgumentException("processingInstructionRequestが必要です。");
        }

        ProcessingInstructionRequest request;
        try {
            request = objectMapper.convertValue(payload, ProcessingInstructionRequest.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("加工指示作成リクエストが不正です。", e);
        }

        if(request == null) {
            throw new IllegalArgumentException("加工指示作成リクエストは必須です。");
        }

        var violations = validator.validate(request);
        if(!violations.isEmpty()) {
            throw new ConstraintViolationException("加工指示作成リクエストが不正です。", violations);
        }

        PurchaseOrder purchaseOrder = entityManager.find(PurchaseOrder.class, request.purchaseOrderId(), LockModeType.PESSIMISTIC_WRITE);


        if(purchaseOrder == null) {
            throw ApiBusinessException.notFound("製品発注書が存在しません。");
        }

        if (!purchaseOrder.getProject().getId().equals(context.businessId())) {
            throw new IllegalArgumentException("製品発注書の案件とWorkflowの案件が一致しません。");
        }

        if (purchaseOrder.getStatus() != PurchaseOrderStatus.ORDER_APPROVED) {
            throw ApiBusinessException.conflict("承認済みの製品発注書から加工指示を作成してください");
        }

        service.create(request, context.executedBy());
    }
}
