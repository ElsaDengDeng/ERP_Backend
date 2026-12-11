package com.erp.online.purchaseorder.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderRequest(
    @NotBlank
    @Size(max = 30)
    String purchaseOrderNo,

    @NotNull
    @Positive
    Long projectId,

    @NotNull
    @Positive
    Long supplierId,

    @NotNull
    LocalDate orderDate,

    @NotBlank
    @Size(min = 3, max = 3)
    String currencyCode,

    @Size(max = 30)
    String paymentTermCode,

    @Size(max = 30)
    String deliveryTermCode,

    String remarks,

    @NotEmpty
    List<@Valid Detail> details,

    @Positive Long companyId,
    @Positive Long departmentId

) {
    // 内部の旧呼出元とのソース互換。会社未設定の登録は認可で拒否する。
    public PurchaseOrderRequest(String purchaseOrderNo,Long projectId,Long supplierId,LocalDate orderDate,
            String currencyCode,String paymentTermCode,String deliveryTermCode,String remarks,List<Detail> details) {
        this(purchaseOrderNo,projectId,supplierId,orderDate,currencyCode,paymentTermCode,deliveryTermCode,remarks,details,null,null);
    }
    public record Detail(
        @NotNull
        @Positive
        Integer lineNo,

        @NotNull
        @Positive
        Long productId,

        @NotNull
        @DecimalMin(value = "0.0001")
        BigDecimal orderedQuantity,

        @NotBlank
        @Size(max = 10)
        String unitCode,

        @NotNull
        @DecimalMin(value = "0.0")
        BigDecimal unitPrice,

        LocalDate requestedDeliveryDate,

        String remarks
    ) {
    }
}
