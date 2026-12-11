package com.erp.online.workflow.action;

import org.springframework.stereotype.Component;

import com.erp.online.processinginstruction.application.ProcessingInstructionService;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;
import com.erp.online.workflow.domain.WorkflowAction;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import tools.jackson.databind.ObjectMapper;

@Component
public class CreateProcessingInstructionActionHandler implements WorkflowActionHandler {

    private static final String HANDLER_KEY = "CREATE_PROCESSING_INSTRUCTION";

    private final ProcessingInstructionService processingInstructionService;

    private final ObjectMapper objectMapper;

    private final Validator validator;

    public CreateProcessingInstructionActionHandler(
            ProcessingInstructionService processingInstructionService,
            ObjectMapper objectMapper,
            Validator validator) {
        this.processingInstructionService = processingInstructionService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(WorkflowAction action, WorkflowExecutionContext context) {
        if (!"PURCHASE_ORDER".equals(context.businessType())) {
            throw new IllegalArgumentException("製品発注書単位のWorkflowが必要です。");
        }
        Object payload = context.get("processingInstructionRequest");

        if (payload == null) {
            throw new IllegalArgumentException(
                    "processingInstructionRequestが必要です。");
        }

        ProcessingInstructionRequest request;

        try {
            request = objectMapper.convertValue(payload, ProcessingInstructionRequest.class);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("processingInstructionRequestが不正です。", exception);
        }

        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(
                    "processingInstructionRequestが不正です。",
                    violations);
        }

        if (!context.businessId().equals(request.purchaseOrderId())) {

            throw new IllegalArgumentException(
                    "Workflow対象PurchaseOrderと"
                            + "加工指示のPurchaseOrderが一致しません。");
        }

        processingInstructionService.create(request, context.executedBy());
    }
}
