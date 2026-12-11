package com.erp.online.processinginstruction.repository;

import java.time.LocalDate;

import com.erp.online.processinginstruction.domain.ProcessingInstructionStatus;

public record ProcessingInstructionListQueryRow(
    Long processingInstructionId,
    String instructionNo,
    Long purchaseOrderId,
    Long factoryId,
    LocalDate instructionDate,
    LocalDate plannedStartDate,
    LocalDate plannedEndDate,
    ProcessingInstructionStatus status
) {
}
