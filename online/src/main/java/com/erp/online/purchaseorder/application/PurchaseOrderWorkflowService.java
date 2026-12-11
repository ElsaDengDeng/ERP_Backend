package com.erp.online.purchaseorder.application;

import org.springframework.stereotype.Service;

import com.erp.online.purchaseorder.domain.PurchaseOrder;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;

import jakarta.transaction.Transactional;

@Service
public class PurchaseOrderWorkflowService {
    private final PurchaseOrderRepository repository;

    public PurchaseOrderWorkflowService(PurchaseOrderRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void approve(Long purchaseOrderId, String executeBy) {
        PurchaseOrder purchaseOrder = repository.findWithDetailsById(purchaseOrderId)
                .orElseThrow(() -> new IllegalArgumentException("PurchaseOrderが存在しません: "
                        + purchaseOrderId));

        purchaseOrder.approve(executeBy);
    }
}
