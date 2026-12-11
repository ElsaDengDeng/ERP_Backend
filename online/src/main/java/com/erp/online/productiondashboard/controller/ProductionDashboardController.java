package com.erp.online.productiondashboard.controller;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.erp.online.productiondashboard.application.ProductionDashboardService;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardFilter;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse;

@RestController
@RequestMapping("/api/production-dashboard")
public class ProductionDashboardController {

    private final ProductionDashboardService service;
    private final Clock clock;

    public ProductionDashboardController(
            ProductionDashboardService service,
            Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @GetMapping
    public ProductionDashboardResponse getDashboard(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long factoryId,
            @RequestParam(required = false) ProductionDashboardFilter.Status status,
            @RequestParam(required = false) String keyword) {

        ProductionDashboardFilter filter = ProductionDashboardFilter.normalize(
                from,
                to,
                projectId,
                factoryId,
                status,
                keyword,
                clock);

        return service.getDashboard(filter);
    }
}
