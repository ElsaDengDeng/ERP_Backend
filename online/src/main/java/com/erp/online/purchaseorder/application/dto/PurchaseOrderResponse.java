package com.erp.online.purchaseorder.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderResponse(
    Long purchaseOrderId,
    String purchaseOrderNo,
    Long  projectId,
    String projectName,
    Long supplierId,
    String supplierName,
    LocalDate orderDate,
    String currencyCode,
    String status,
    String paymentTermCode,
    String deliveryTermCode,
    String remarks,
    List<Detail> details
) {
    public record Detail(
        Long purchaseOrderDetailId,

        Integer lineNo,

        Long productId,
        String productCode,
        String productName,

        BigDecimal orderedQuantity,

        String unitCode,

        BigDecimal unitPrice,

        LocalDate requestedDeliveryDate,

        String remarks
    ) {
    }
}