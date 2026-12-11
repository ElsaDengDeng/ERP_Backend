package com.erp.online.purchaseorder.application.dto;

import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PurchaseOrderApprovalRequest(
        @NotNull @Valid ProcessingInstructionRequest processingInstruction) {
                
}
