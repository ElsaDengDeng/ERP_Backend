package com.erp.online.deliveryschedule.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DeliveryScheduleRequest(
    @NotBlank
    @Size(max = 30)
    String scheduleNo,

    @NotBlank
    @Positive
    Long processingInstructionId,

    @NotNull
    @Positive
    Long purchaseOrderId,

    @NotNull
    LocalDate scheduleDate,

    @Size(max = 200)
    String destinationName,

    @Size(max = 200)
    String destinationAddress,

    @Size(max = 500)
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
        Long processingInstructionDetailId,

        @NotNull
        @DecimalMin("0.0001")
        @Digits(integer = 14, fraction = 4)
        BigDecimal scheduledQuantity,

        @NotBlank
        @Size(max = 10)
        String unitCode,

        @Size(max = 500)
        String detailRemarks

    ) {
    }
}
