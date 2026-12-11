package com.erp.online.productiondashboard.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.productiondashboard.application.dto.ProductionDashboardFilter;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse;
import com.erp.online.productiondashboard.repository.ProductionDashboardQueryRepository;

@Service
public class ProductionDashboardService {

    private final ProductionDashboardQueryRepository repository;
    private final Clock clock;

    public ProductionDashboardService(
            ProductionDashboardQueryRepository repository,
            Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ProductionDashboardResponse getDashboard(
            ProductionDashboardFilter filter) {
        LocalDate today = LocalDate.now(clock);
        OffsetDateTime generatedAt = OffsetDateTime.now(clock);
        return repository.findDashboard(filter, today, generatedAt);
    }
}
