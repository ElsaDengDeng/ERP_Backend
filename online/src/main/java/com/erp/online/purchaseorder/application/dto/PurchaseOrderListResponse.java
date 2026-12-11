package com.erp.online.purchaseorder.application.dto;

import java.time.LocalDate;

public record PurchaseOrderListResponse(
        Long purchaseOrderId,
        String purchaseOrderNo,
        Long projectId,
        String projectName,
        Long supplierId,
        String supplierName,
        LocalDate orderDate,
        String currencyCode,
        String statusCode,
        LocalDate requestedDeliveryDate) {
}
