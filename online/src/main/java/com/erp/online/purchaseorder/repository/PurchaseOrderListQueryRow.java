package com.erp.online.purchaseorder.repository;

import com.erp.online.purchaseorder.domain.PurchaseOrderStatus;

import java.time.LocalDate;

public record PurchaseOrderListQueryRow(
        Long purchaseOrderId,
        String purchaseOrderNo,
        Long projectId,
        String projectName,
        Long supplierId,
        String supplierName,
        LocalDate orderDate,
        String currencyCode,
        PurchaseOrderStatus statusCode,
        LocalDate requestedDeliveryDate) {
}
