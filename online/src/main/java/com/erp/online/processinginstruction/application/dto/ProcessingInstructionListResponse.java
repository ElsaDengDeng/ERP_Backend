package com.erp.online.processinginstruction.application.dto;

import java.time.LocalDate;

public record ProcessingInstructionListResponse(
    Long processingInstructionId,
    String instructionNo,
    Long purchaseOrderId,
    Long factoryId,
    LocalDate instructionDate,
    LocalDate plannedStartDate,
    LocalDate plannedEndDate,
    String status
) {
        
}
