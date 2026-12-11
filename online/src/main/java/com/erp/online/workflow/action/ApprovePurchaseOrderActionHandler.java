package com.erp.online.workflow.action;

import org.springframework.stereotype.Component;

import com.erp.online.purchaseorder.application.PurchaseOrderWorkflowService;
import com.erp.online.workflow.domain.WorkflowAction;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

@Component
public class ApprovePurchaseOrderActionHandler implements WorkflowActionHandler {
    private static final String HANDLER_KEY = "APPROVE_PURCHASE_ORDER";

    private final PurchaseOrderWorkflowService purchaseOrderWorkflowService;

    public ApprovePurchaseOrderActionHandler(PurchaseOrderWorkflowService purchaseOrderWorkflowService) {
        this.purchaseOrderWorkflowService = purchaseOrderWorkflowService;
    }

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(WorkflowAction action, WorkflowExecutionContext context) {
        if (!"PURCHASE_ORDER".equals(context.businessType())) {
            throw new IllegalArgumentException("PURCHASE_ORDER以外では"
                    + "製品発注承認を実行できません。");
        }
        purchaseOrderWorkflowService.approve(context.businessId(), context.executedBy());
    }

}
