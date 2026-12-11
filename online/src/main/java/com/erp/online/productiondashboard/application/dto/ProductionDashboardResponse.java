package com.erp.online.productiondashboard.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record ProductionDashboardResponse(
        OffsetDateTime generatedAt,
        Period period,
        FilterOptions filterOptions,
        Summary summary,
        List<Alert> alerts,
        List<ProgressRow> progress) {

    public record Period(LocalDate from, LocalDate to) {
    }

    public record Option(Long value, String label) {
    }

    public record FilterOptions(
            List<Option> projects,
            List<Option> factories) {
    }

    public record Quantity(
            String unitCode,
            BigDecimal quantity) {
    }

    public record Summary(
            long activeProjectCount,
            long delayedOrderCount,
            List<Quantity> uninstructedQuantities,
            List<Quantity> todayGoodQuantities) {
    }

    public record Alert(
            String type,
            String severity,
            Long purchaseOrderId,
            String purchaseOrderNo,
            String message) {
    }

    public record ProgressRow(
            Long purchaseOrderId,
            String purchaseOrderNo,
            Long projectId,
            String projectNo,
            String projectName,
            List<String> factoryNames,
            String unitCode,
            BigDecimal orderedQuantity,
            BigDecimal instructedQuantity,
            BigDecimal goodQuantity,
            BigDecimal defectQuantity,
            BigDecimal scheduledQuantity,
            BigDecimal remainingQuantity,
            BigDecimal progressRate,
            LocalDate requestedDeliveryDate,
            String risk) {
    }
}
