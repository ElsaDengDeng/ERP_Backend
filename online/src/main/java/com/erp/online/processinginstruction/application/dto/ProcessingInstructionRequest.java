package com.erp.online.processinginstruction.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProcessingInstructionRequest(
    @NotBlank
    @Size(max = 30)
    String instructionNo,

    @NotNull
    @Positive
    Long purchaseOrderId,

    @NotNull
    @Positive
    Long factoryId,

    @NotNull
    LocalDate instructionDate,

    LocalDate plannedStartDate,

    LocalDate plannedEndDate,

    String remarks,

    @NotEmpty
    List<@NotNull @Valid Detail> details
) {
    public record Detail(
        @NotNull
        @Positive
        Integer lineNo,

        @NotNull
        @Positive
        Long purchaseOrderDetailId,

        @NotBlank
        @Size(max = 30)
        String processCode,

        @NotNull
        @DecimalMin(value = "0.0001")
        BigDecimal instructionQuantity,

        @NotBlank
        @Size(max = 10)
        String unitCode,

        String specification
    ) {
    }
}
