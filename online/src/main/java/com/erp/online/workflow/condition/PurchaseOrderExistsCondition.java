package com.erp.online.workflow.condition;

import org.springframework.stereotype.Component;

import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

@Component
public class PurchaseOrderExistsCondition implements WorkflowConditionHandler {
    private final PurchaseOrderRepository purchaseOrderRepository;

    public PurchaseOrderExistsCondition(
            PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @Override
    public String key() {
        return "PURCHASE_ORDER_EXISTS";
    }

    @Override
    public boolean evaluate(
            WorkflowExecutionContext context) {

        return purchaseOrderRepository.existsById(
                context.businessId());
    }
}
