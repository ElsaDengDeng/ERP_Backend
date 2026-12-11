package com.erp.online.purchaseorder.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PurchaseOrderFromSampleRequest(@NotNull @Positive Long sampleRequestId,

        @NotBlank @Size(max = 30) String purchaseOrderNo,

        @NotNull LocalDate orderDate,

        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currencyCode,

        @Size(max = 30) String paymentTermCode,

        @Size(max = 30) String deliveryTermCode,

        @Size(max = 500) String remarks,

        @NotEmpty List<@NotNull @Valid Detail> details

) {
    public record Detail(@NotNull @Positive Integer lineNo,

            @NotNull @Positive Long sampleRequestDetailId,

            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 14, fraction = 4) BigDecimal orderedQuantity,

            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 14, fraction = 4) BigDecimal unitPrice,

            LocalDate requestedDeliveryDate,

            @Size(max = 500) String remarks) {
    }
}