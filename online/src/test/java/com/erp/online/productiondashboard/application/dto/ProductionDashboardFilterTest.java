package com.erp.online.productiondashboard.application.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

class ProductionDashboardFilterTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-09-30T00:00:00Z"),
            ZoneId.of("Asia/Tokyo"));

    @Test
    void appliesCurrentMonthAndDefaultStatus() {
        ProductionDashboardFilter filter = ProductionDashboardFilter.normalize(
                null,
                null,
                null,
                null,
                null,
                "  ",
                CLOCK);

        assertEquals(LocalDate.of(2026, 9, 1), filter.from());
        assertEquals(LocalDate.of(2026, 9, 30), filter.to());
        assertEquals(ProductionDashboardFilter.Status.ALL, filter.status());
        assertEquals("", filter.keyword());
    }

    @Test
    void rejectsReversedPeriod() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ProductionDashboardFilter.normalize(
                        LocalDate.of(2026, 10, 1),
                        LocalDate.of(2026, 9, 1),
                        null,
                        null,
                        null,
                        null,
                        CLOCK));
    }

    @Test
    void trimsKeyword() {
        ProductionDashboardFilter filter = ProductionDashboardFilter.normalize(
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 30),
                1L,
                2L,
                ProductionDashboardFilter.Status.IN_PROGRESS,
                "  PO-001  ",
                CLOCK);

        assertEquals("PO-001", filter.keyword());
        assertEquals(1L, filter.projectId());
        assertEquals(2L, filter.factoryId());
    }
}
