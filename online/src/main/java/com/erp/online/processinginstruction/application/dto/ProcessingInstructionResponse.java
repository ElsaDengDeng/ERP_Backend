package com.erp.online.processinginstruction.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProcessingInstructionResponse(
    Long processingInstructionId,

    String instructionNo,

    Long purchaseOrderId,

    Long factoryId,

    LocalDate instructionDate,

    LocalDate plannedStartDate,

    LocalDate plannedEndDate,

    String status,

    String remarks,

    List<Detail> details
) {
     public record Detail(

        Long processingInstructionDetailId,

        Integer lineNo,

        Long purchaseOrderDetailId,

        String processCode,

        BigDecimal instructionQuantity,

        String unitCode,

        String specification
    ) {
    }
}
