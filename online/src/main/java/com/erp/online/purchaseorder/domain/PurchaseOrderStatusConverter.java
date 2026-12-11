package com.erp.online.purchaseorder.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class PurchaseOrderStatusConverter
        implements AttributeConverter<PurchaseOrderStatus, String> {

    @Override
    public String convertToDatabaseColumn(PurchaseOrderStatus status) {
        return status == null ? null : status.name();
    }

    @Override
    public PurchaseOrderStatus convertToEntityAttribute(String databaseValue) {
        return PurchaseOrderStatus.fromDatabaseValue(databaseValue);
    }
}
