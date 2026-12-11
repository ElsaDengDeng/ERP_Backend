package com.erp.online.purchaseorder.domain;

public enum PurchaseOrderStatus {

    ORDER_CREATED,
    ORDER_APPROVED,
    CANCELLED;

    /**
     * DBに残っている旧Status Codeを現在のDomain Statusへ正規化する。
     */
    public static PurchaseOrderStatus fromDatabaseValue(String value) {
        if (value == null) {
            return null;
        }

        return switch (value) {
            case "ORDERED" -> ORDER_CREATED;
            default -> PurchaseOrderStatus.valueOf(value);
        };
    }
}
