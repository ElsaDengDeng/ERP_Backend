package com.erp.online.processinginstruction.application;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.master.repository.FactoryRepository;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionDraftResponse;
import com.erp.online.purchaseorder.domain.PurchaseOrder;
import com.erp.online.purchaseorder.domain.PurchaseOrderStatus;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;

@Service
public class ProcessingInstructionDraftService {
    private final PurchaseOrderRepository purchaseOrderRepository;

    private final FactoryRepository factoryRepository;

    public ProcessingInstructionDraftService(
            PurchaseOrderRepository purchaseOrderRepository,
            FactoryRepository factoryRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.factoryRepository = factoryRepository;
    }

    @Transactional(readOnly = true)
    public ProcessingInstructionDraftResponse prepare(Long purchaseOrderId) {
        PurchaseOrder purchaseOrder = purchaseOrderRepository.findWithDetailsById(purchaseOrderId)
                .orElseThrow(() -> new IllegalArgumentException("PurchaseOrderが存在しません: "
                        + purchaseOrderId));
        if (purchaseOrder.getStatus() != PurchaseOrderStatus.ORDER_APPROVED) {
            throw new IllegalArgumentException("承認済の製品発注のみ "
                    + "加工指示を作成できます。");
        }

        var details = purchaseOrder.getDetails()
                .stream().map(detail -> new ProcessingInstructionDraftResponse.Detail(
                        detail.getLineNo(),
                        detail.getId(),
                        detail.getProduct().getCode(),
                        detail.getProduct().getName(),
                        null,
                        detail.getOrderedQuantity(),
                        detail.getUnitCode(),
                        null))
                .toList();

        var factoryOptions = factoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(factory -> new ProcessingInstructionDraftResponse.SelectOption(
                        factory.getId(),
                        factory.getCode() + " - " + factory.getName()))
                .toList();

        return new ProcessingInstructionDraftResponse(
                new ProcessingInstructionDraftResponse.SourcePurchaseOrder(
                        purchaseOrder.getId(),
                        purchaseOrder.getPurchaseOrderNo(),
                        purchaseOrder.getSupplier().getName()),
                new ProcessingInstructionDraftResponse.Draft(
                        null,
                        purchaseOrder.getId(),
                        null,
                        LocalDate.now(),
                        null,
                        null,
                        null,
                        details),
                factoryOptions);
    }
}
