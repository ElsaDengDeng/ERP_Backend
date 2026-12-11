package com.erp.online.estimateSampleRequest.application.dto;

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

public record EstimateSampleRequestRequest(@NotBlank @Size(max = 30) String requestNo,

        @NotNull @Positive Long projectId,

        @NotNull @Positive Long supplierId,

        @NotNull LocalDate requestDate,

        LocalDate dueDate,

        @Size(max = 30) String typeCode,

        @Size(max = 500) String remarks,

        @NotEmpty List<@NotNull @Valid Detail> details) {
    public record Detail(@NotNull @Positive Integer lineNo,

            @NotNull @Positive Long productId,

            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 14, fraction = 4) BigDecimal requestQuantity,

            @NotNull @DecimalMin("0") @Digits(integer = 14, fraction = 4) BigDecimal sampleQuantity,

            @NotBlank @Size(max = 10) String unitCode,

            @DecimalMin("0") @Digits(integer = 14, fraction = 4) BigDecimal targetUnitPrice,

            @Size(max = 500) String specification) {
    }
}