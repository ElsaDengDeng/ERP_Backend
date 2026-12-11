package com.erp.online.workflow.action;

import org.springframework.stereotype.Component;

import com.erp.online.purchaseorder.application.PurchaseOrderFromSampleRequestService;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderFromSampleRequest;
import com.erp.online.workflow.domain.WorkflowAction;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import tools.jackson.databind.ObjectMapper;

@Component
public class CreatePurchaseOrderFromSampleActionHandler implements WorkflowActionHandler {
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final PurchaseOrderFromSampleRequestService service;

    public CreatePurchaseOrderFromSampleActionHandler(ObjectMapper objectMapper, Validator validator,
            PurchaseOrderFromSampleRequestService purchaseOrderFromSampleRequestService) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        this.service = purchaseOrderFromSampleRequestService;
    }

    @Override
    public String handlerKey() {
        return "CREATE_PURCHASE_ORDER_FROM_SAMPLE";
    }

    @Override
    public void execute(WorkflowAction action, WorkflowExecutionContext context) {
        if (!"PROJECT".equals(context.businessType()) && !"SAMPLE_REQUEST".equals(context.businessType())) {
            throw new IllegalArgumentException("案件または見積依頼単位のWorkflowが必要です。");
        }

        Object payload = context.get("purchaseOrderRequest");

        if (payload == null) {
            throw new IllegalArgumentException("purchaseOrderRequestが必要です。");
        }

        PurchaseOrderFromSampleRequest request;

        try {
            request = objectMapper.convertValue(payload, PurchaseOrderFromSampleRequest.class);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException( "製品発注書作成リクエストが不正です。", e);
        }

        if (request == null) {
            throw new IllegalArgumentException("製品発注書作成リクエストは必須です。");
        }

        var violations = validator.validate(request);

        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("製品発注書作成リクエストが不正です。", violations);
        }

        if ("SAMPLE_REQUEST".equals(context.businessType())) {
            service.createForSampleRequest(context.businessId(), request, context.executedBy());
        } else {
            service.createForProject(context.businessId(), request, context.executedBy());
        }
    }
}
