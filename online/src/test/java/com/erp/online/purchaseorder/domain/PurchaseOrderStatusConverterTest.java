package com.erp.online.purchaseorder.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchaseOrderStatusConverterTest {
    private final PurchaseOrderStatusConverter converter =
            new PurchaseOrderStatusConverter();

    @Test
    void convertsLegacyOrderedToOrderCreated() {
        assertEquals(
                PurchaseOrderStatus.ORDER_CREATED,
                converter.convertToEntityAttribute("ORDERED"));
    }

    @Test
    void preservesCurrentStatusCode() {
        assertEquals(
                PurchaseOrderStatus.ORDER_APPROVED,
                converter.convertToEntityAttribute("ORDER_APPROVED"));
    }

    @Test
    void writesOnlyCanonicalStatusCode() {
        assertEquals(
                "ORDER_CREATED",
                converter.convertToDatabaseColumn(PurchaseOrderStatus.ORDER_CREATED));
    }

    @Test
    void rejectsUnknownStatusCode() {
        assertThrows(
                IllegalArgumentException.class,
                () -> converter.convertToEntityAttribute("UNKNOWN_STATUS"));
    }
}
