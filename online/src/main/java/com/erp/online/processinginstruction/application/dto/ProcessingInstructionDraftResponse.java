package com.erp.online.processinginstruction.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProcessingInstructionDraftResponse(
    SourcePurchaseOrder sourcePurchaseOrder,
    Draft draft,
    List<SelectOption> factoryOptions
) {
    public record SourcePurchaseOrder(
        Long purchaseOrderId,
        String purchaseOrderNo,
        String supplierName
    ) {
    }

    public record Draft(
        String instructionNo,
        Long purchaseOrderId,
        Long factoryId,
        LocalDate instructionDate,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        String remarks,
        List<Detail> details
    ) {
    }

    public record Detail(
        Integer lineNo,
        Long purchaseOrderDetailId,
        String productCode,
        String productName,
        String processCode,
        BigDecimal instructionQuantity,
        String unitCode,
        String specification
    ) {
    }

    public record SelectOption(
        Long value,
        String label
    ) {
    }
}
