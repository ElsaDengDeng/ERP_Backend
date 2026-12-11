package com.erp.online.productiondashboard.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.productiondashboard.application.dto.ProductionDashboardFilter;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse;

@SpringBootTest
@Transactional(readOnly = true)
class ProductionDashboardQueryRepositoryTest {

    @Autowired
    private ProductionDashboardQueryRepository repository;

    @Test
    void executesDashboardQueriesAgainstConfiguredDatabase() {
        ProductionDashboardFilter filter = new ProductionDashboardFilter(
                LocalDate.of(2020, 1, 1),
                LocalDate.of(2030, 12, 31),
                null,
                null,
                ProductionDashboardFilter.Status.ALL,
                "");

        ProductionDashboardResponse response = repository.findDashboard(
                filter,
                LocalDate.of(2026, 9, 30),
                OffsetDateTime.parse("2026-09-30T12:00:00+09:00"));

        assertNotNull(response.summary());
        assertNotNull(response.progress());
        assertNotNull(response.filterOptions());
        assertEquals(filter.from(), response.period().from());
        assertEquals(filter.to(), response.period().to());
    }
}
