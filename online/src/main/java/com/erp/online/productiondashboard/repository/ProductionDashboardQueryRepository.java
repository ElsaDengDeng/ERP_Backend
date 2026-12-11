package com.erp.online.productiondashboard.repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.erp.online.productiondashboard.application.dto.ProductionDashboardFilter;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.Alert;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.FilterOptions;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.Option;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.Period;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.ProgressRow;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.Quantity;
import com.erp.online.productiondashboard.application.dto.ProductionDashboardResponse.Summary;

@Repository
public class ProductionDashboardQueryRepository {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private static final String PROGRESS_SQL = """
            WITH instruction_totals AS (
                SELECT
                    detail.PurchaseOrderDetail_ID,
                    SUM(detail.ProcessingInstructionDetail_Quantity)
                        AS InstructedQuantity
                FROM E_ProcessingInstructionDetail detail
                INNER JOIN E_ProcessingInstruction instruction
                    ON instruction.ProcessingInstruction_ID =
                       detail.ProcessingInstruction_ID
                WHERE instruction.ProcessingInstruction_StatusCode <> 'CANCELLED'
                GROUP BY detail.PurchaseOrderDetail_ID
            ),
            production_totals AS (
                SELECT
                    instructionDetail.PurchaseOrderDetail_ID,
                    SUM(reportDetail.ProductionReportDetail_GoodQuantity)
                        AS GoodQuantity,
                    SUM(reportDetail.ProductionReportDetail_DefectQuantity)
                        AS DefectQuantity
                FROM E_ProductionReportDetail reportDetail
                INNER JOIN E_ProductionReport report
                    ON report.ProductionReport_ID =
                       reportDetail.ProductionReport_ID
                INNER JOIN E_ProcessingInstructionDetail instructionDetail
                    ON instructionDetail.ProcessingInstructionDetail_ID =
                       reportDetail.ProcessingInstructionDetail_ID
                WHERE report.ProductionReport_StatusCode <> 'CANCELLED'
                GROUP BY instructionDetail.PurchaseOrderDetail_ID
            ),
            delivery_totals AS (
                SELECT
                    instructionDetail.PurchaseOrderDetail_ID,
                    SUM(scheduleDetail.DeliveryScheduleDetail_Quantity)
                        AS ScheduledQuantity
                FROM E_DeliveryScheduleDetail scheduleDetail
                INNER JOIN E_DeliverySchedule schedule
                    ON schedule.DeliverySchedule_ID =
                    scheduleDetail.DeliverySchedule_ID
                INNER JOIN E_ProcessingInstructionDetail instructionDetail
                    ON instructionDetail.ProcessingInstructionDetail_ID =
                    scheduleDetail.ProcessingInstructionDetail_ID
                WHERE schedule.DeliverySchedule_Status <> 'CANCELLED'
                GROUP BY instructionDetail.PurchaseOrderDetail_ID
            ),
            factory_name_source AS (
                SELECT DISTINCT
                    instruction.PurchaseOrder_ID,
                    factory.Factory_Name
                FROM E_ProcessingInstruction instruction
                INNER JOIN M_Factory factory
                    ON factory.Factory_ID = instruction.Factory_ID
                WHERE instruction.ProcessingInstruction_StatusCode <> 'CANCELLED'
            ),
            factory_names AS (
                SELECT
                    PurchaseOrder_ID,
                    STRING_AGG(
                        CONVERT(NVARCHAR(MAX), Factory_Name),
                        N' / '
                    ) AS FactoryNames
                FROM factory_name_source
                GROUP BY PurchaseOrder_ID
            )
            SELECT
                purchaseOrder.PurchaseOrder_ID,
                purchaseOrder.PurchaseOrder_No,
                project.Project_ID,
                project.Project_No,
                project.Project_Name,
                COALESCE(factoryNames.FactoryNames, N'') AS FactoryNames,
                orderDetail.PurchaseOrderDetail_UnitCode AS UnitCode,
                SUM(orderDetail.PurchaseOrderDetail_OrderedQuantity)
                    AS OrderedQuantity,
                SUM(COALESCE(instructionTotals.InstructedQuantity, 0))
                    AS InstructedQuantity,
                SUM(COALESCE(productionTotals.GoodQuantity, 0))
                    AS GoodQuantity,
                SUM(COALESCE(productionTotals.DefectQuantity, 0))
                    AS DefectQuantity,
                SUM(COALESCE(deliveryTotals.ScheduledQuantity, 0))
                    AS ScheduledQuantity,
                MIN(orderDetail.PurchaseOrderDetail_RequestedDeliveryDate)
                    AS RequestedDeliveryDate
            FROM E_PurchaseOrder purchaseOrder
            INNER JOIN M_Project project
                ON project.Project_ID = purchaseOrder.Project_ID
            INNER JOIN E_PurchaseOrderDetail orderDetail
                ON orderDetail.PurchaseOrder_ID =
                   purchaseOrder.PurchaseOrder_ID
            LEFT JOIN instruction_totals instructionTotals
                ON instructionTotals.PurchaseOrderDetail_ID =
                   orderDetail.PurchaseOrderDetail_ID
            LEFT JOIN production_totals productionTotals
                ON productionTotals.PurchaseOrderDetail_ID =
                   orderDetail.PurchaseOrderDetail_ID
            LEFT JOIN delivery_totals deliveryTotals
                ON deliveryTotals.PurchaseOrderDetail_ID  =
                   orderDetail.PurchaseOrderDetail_ID
            LEFT JOIN factory_names factoryNames
                ON factoryNames.PurchaseOrder_ID =
                   purchaseOrder.PurchaseOrder_ID
            WHERE purchaseOrder.PurchaseOrder_StatusCode <> 'CANCELLED'
              AND COALESCE(
                    orderDetail.PurchaseOrderDetail_RequestedDeliveryDate,
                    purchaseOrder.PurchaseOrder_Date
                  ) BETWEEN :from AND :to
            """;

    private static final String PROGRESS_GROUP_BY = """
            GROUP BY
                purchaseOrder.PurchaseOrder_ID,
                purchaseOrder.PurchaseOrder_No,
                project.Project_ID,
                project.Project_No,
                project.Project_Name,
                factoryNames.FactoryNames,
                orderDetail.PurchaseOrderDetail_UnitCode
            ORDER BY
                RequestedDeliveryDate,
                purchaseOrder.PurchaseOrder_No,
                orderDetail.PurchaseOrderDetail_UnitCode
            """;

    private static final String TODAY_PRODUCTION_SQL = """
            SELECT
                reportDetail.ProductionReportDetail_UnitCode AS UnitCode,
                SUM(reportDetail.ProductionReportDetail_GoodQuantity)
                    AS Quantity
            FROM E_ProductionReportDetail reportDetail
            INNER JOIN E_ProductionReport report
                ON report.ProductionReport_ID =
                   reportDetail.ProductionReport_ID
            INNER JOIN E_ProcessingInstructionDetail instructionDetail
                ON instructionDetail.ProcessingInstructionDetail_ID =
                   reportDetail.ProcessingInstructionDetail_ID
            INNER JOIN E_ProcessingInstruction instruction
                ON instruction.ProcessingInstruction_ID =
                   instructionDetail.ProcessingInstruction_ID
            WHERE report.ProductionReport_Date = :today
              AND report.ProductionReport_StatusCode <> 'CANCELLED'
              AND instruction.PurchaseOrder_ID IN (:purchaseOrderIds)
            GROUP BY reportDetail.ProductionReportDetail_UnitCode
            ORDER BY reportDetail.ProductionReportDetail_UnitCode
            """;

    private static final String PROJECT_OPTIONS_SQL = """
            SELECT DISTINCT
                project.Project_ID AS OptionValue,
                CONCAT(project.Project_No, N' ', project.Project_Name)
                    AS OptionLabel
            FROM M_Project project
            INNER JOIN E_PurchaseOrder purchaseOrder
                ON purchaseOrder.Project_ID = project.Project_ID
            WHERE purchaseOrder.PurchaseOrder_StatusCode <> 'CANCELLED'
            ORDER BY OptionLabel
            """;

    private static final String FACTORY_OPTIONS_SQL = """
            SELECT
                Factory_ID AS OptionValue,
                CONCAT(Factory_Code, N' ', Factory_Name) AS OptionLabel
            FROM M_Factory
            WHERE Factory_Active = 1
            ORDER BY Factory_Code
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ProductionDashboardQueryRepository(
            NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ProductionDashboardResponse findDashboard(
            ProductionDashboardFilter filter,
            LocalDate today,
            OffsetDateTime generatedAt) {
        List<ProgressRow> progress = findProgress(filter, today);
        List<Quantity> todayGoodQuantities = findTodayGoodQuantities(
                progress,
                today);

        Summary summary = createSummary(progress, todayGoodQuantities);
        List<Alert> alerts = createAlerts(progress);

        return new ProductionDashboardResponse(
                generatedAt,
                new Period(filter.from(), filter.to()),
                new FilterOptions(
                        findOptions(PROJECT_OPTIONS_SQL),
                        findOptions(FACTORY_OPTIONS_SQL)),
                summary,
                alerts,
                progress);
    }

    private List<ProgressRow> findProgress(
            ProductionDashboardFilter filter,
            LocalDate today) {
        StringBuilder sql = new StringBuilder(PROGRESS_SQL);
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("from", filter.from())
                .addValue("to", filter.to());

        if (filter.hasProjectFilter()) {
            sql.append(" AND project.Project_ID = :projectId\n");
            parameters.addValue("projectId", filter.projectId());
        }

        if (filter.hasFactoryFilter()) {
            sql.append("""
                     AND EXISTS (
                        SELECT 1
                        FROM E_ProcessingInstruction filterInstruction
                        WHERE filterInstruction.PurchaseOrder_ID =
                              purchaseOrder.PurchaseOrder_ID
                          AND filterInstruction.Factory_ID = :factoryId
                          AND filterInstruction.ProcessingInstruction_StatusCode
                              <> 'CANCELLED'
                    )
                    """);
            parameters.addValue("factoryId", filter.factoryId());
        }

        if (filter.hasKeyword()) {
            sql.append("""
                     AND (
                        purchaseOrder.PurchaseOrder_No LIKE :keyword ESCAPE '\\'
                        OR project.Project_No LIKE :keyword ESCAPE '\\'
                        OR project.Project_Name LIKE :keyword ESCAPE '\\'
                    )
                    """);
            parameters.addValue(
                    "keyword",
                    "%" + escapeLikeValue(filter.keyword()) + "%");
        }

        sql.append(PROGRESS_GROUP_BY);

        return jdbcTemplate.query(sql.toString(), parameters, progressRowMapper(today))
                .stream()
                .filter(row -> matchesStatus(row, filter.status(), today))
                .toList();
    }

    private RowMapper<ProgressRow> progressRowMapper(LocalDate today) {
        return (resultSet, rowNumber) -> toProgressRow(resultSet, today);
    }

    private ProgressRow toProgressRow(
            ResultSet resultSet,
            LocalDate today) throws SQLException {
        BigDecimal ordered = value(resultSet, "OrderedQuantity");
        BigDecimal instructed = value(resultSet, "InstructedQuantity");
        BigDecimal good = value(resultSet, "GoodQuantity");
        BigDecimal defect = value(resultSet, "DefectQuantity");
        BigDecimal scheduled = value(resultSet, "ScheduledQuantity");
        BigDecimal remaining = ordered.subtract(good).max(BigDecimal.ZERO);
        BigDecimal progressRate = ordered.signum() == 0
                ? BigDecimal.ZERO
                : good.multiply(HUNDRED)
                        .divide(ordered, 1, RoundingMode.HALF_UP);
        LocalDate requestedDeliveryDate = resultSet.getObject(
                "RequestedDeliveryDate",
                LocalDate.class);

        return new ProgressRow(
                resultSet.getLong("PurchaseOrder_ID"),
                resultSet.getString("PurchaseOrder_No"),
                resultSet.getLong("Project_ID"),
                resultSet.getString("Project_No"),
                resultSet.getString("Project_Name"),
                splitFactoryNames(resultSet.getString("FactoryNames")),
                resultSet.getString("UnitCode"),
                ordered,
                instructed,
                good,
                defect,
                scheduled,
                remaining,
                progressRate,
                requestedDeliveryDate,
                risk(ordered, instructed, good, requestedDeliveryDate, today));
    }

    private List<Quantity> findTodayGoodQuantities(
            List<ProgressRow> progress,
            LocalDate today) {
        Set<Long> purchaseOrderIds = progress.stream()
                .map(ProgressRow::purchaseOrderId)
                .collect(Collectors.toSet());

        if (purchaseOrderIds.isEmpty()) {
            return List.of();
        }

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("today", today)
                .addValue("purchaseOrderIds", purchaseOrderIds);

        return jdbcTemplate.query(
                TODAY_PRODUCTION_SQL,
                parameters,
                (resultSet, rowNumber) -> new Quantity(
                        resultSet.getString("UnitCode"),
                        value(resultSet, "Quantity")));
    }

    private Summary createSummary(
            List<ProgressRow> progress,
            List<Quantity> todayGoodQuantities) {
        long activeProjectCount = progress.stream()
                .filter(row -> row.goodQuantity().compareTo(row.orderedQuantity()) < 0)
                .map(ProgressRow::projectId)
                .distinct()
                .count();

        long delayedOrderCount = progress.stream()
                .filter(row -> "DELAYED".equals(row.risk()))
                .map(ProgressRow::purchaseOrderId)
                .distinct()
                .count();

        Map<String, BigDecimal> uninstructedByUnit = new TreeMap<>();
        for (ProgressRow row : progress) {
            BigDecimal uninstructed = row.orderedQuantity()
                    .subtract(row.instructedQuantity())
                    .max(BigDecimal.ZERO);
            uninstructedByUnit.merge(
                    row.unitCode(),
                    uninstructed,
                    BigDecimal::add);
        }

        return new Summary(
                activeProjectCount,
                delayedOrderCount,
                toQuantities(uninstructedByUnit),
                todayGoodQuantities);
    }

    private List<Alert> createAlerts(List<ProgressRow> progress) {
        List<Alert> alerts = new ArrayList<>();

        for (ProgressRow row : progress) {
            if ("DELAYED".equals(row.risk())) {
                alerts.add(new Alert(
                        "PRODUCTION_DELAY",
                        "ERROR",
                        row.purchaseOrderId(),
                        row.purchaseOrderNo(),
                        "希望納期を超過しています（"
                                + row.unitCode()
                                + "、残数 "
                                + row.remainingQuantity().stripTrailingZeros().toPlainString()
                                + "）。"));
                continue;
            }

            BigDecimal uninstructed = row.orderedQuantity()
                    .subtract(row.instructedQuantity())
                    .max(BigDecimal.ZERO);
            if (uninstructed.signum() > 0) {
                alerts.add(new Alert(
                        "UNINSTRUCTED_QUANTITY",
                        "WARNING",
                        row.purchaseOrderId(),
                        row.purchaseOrderNo(),
                        "加工指示が未割当です（"
                                + row.unitCode()
                                + "、未指示 "
                                + uninstructed.stripTrailingZeros().toPlainString()
                                + "）。"));
            }
        }

        return alerts.stream()
                .sorted(Comparator.comparingInt(this::severityOrder))
                .limit(20)
                .toList();
    }

    private List<Option> findOptions(String sql) {
        return jdbcTemplate.query(
                sql,
                new MapSqlParameterSource(),
                (resultSet, rowNumber) -> new Option(
                        resultSet.getLong("OptionValue"),
                        resultSet.getString("OptionLabel")));
    }

    private boolean matchesStatus(
            ProgressRow row,
            ProductionDashboardFilter.Status status,
            LocalDate today) {
        if (status == ProductionDashboardFilter.Status.ALL) {
            return true;
        }

        boolean completed = row.goodQuantity()
                .compareTo(row.orderedQuantity()) >= 0;
        boolean delayed = isDelayed(
                row.orderedQuantity(),
                row.goodQuantity(),
                row.requestedDeliveryDate(),
                today);

        return switch (status) {
            case NOT_STARTED -> row.instructedQuantity().signum() == 0;
            case IN_PROGRESS -> row.instructedQuantity().signum() > 0
                    && !completed
                    && !delayed;
            case DELAYED -> delayed;
            case COMPLETED -> completed;
            case ALL -> true;
        };
    }

    private String risk(
            BigDecimal ordered,
            BigDecimal instructed,
            BigDecimal good,
            LocalDate requestedDeliveryDate,
            LocalDate today) {
        if (isDelayed(ordered, good, requestedDeliveryDate, today)) {
            return "DELAYED";
        }

        boolean incomplete = good.compareTo(ordered) < 0;
        boolean deliveryApproaching = requestedDeliveryDate != null
                && !requestedDeliveryDate.isAfter(today.plusDays(7));
        boolean instructionMissing = instructed.compareTo(ordered) < 0;

        return incomplete && (deliveryApproaching || instructionMissing)
                ? "WARNING"
                : "NORMAL";
    }

    private boolean isDelayed(
            BigDecimal ordered,
            BigDecimal good,
            LocalDate requestedDeliveryDate,
            LocalDate today) {
        return requestedDeliveryDate != null
                && requestedDeliveryDate.isBefore(today)
                && good.compareTo(ordered) < 0;
    }

    private List<String> splitFactoryNames(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return List.of(value.split(" / "));
    }

    private List<Quantity> toQuantities(Map<String, BigDecimal> values) {
        return values.entrySet().stream()
                .filter(entry -> entry.getValue().signum() > 0)
                .map(entry -> new Quantity(entry.getKey(), entry.getValue()))
                .toList();
    }

    private BigDecimal value(
            ResultSet resultSet,
            String columnName) throws SQLException {
        BigDecimal value = resultSet.getBigDecimal(columnName);
        return value != null ? value : BigDecimal.ZERO;
    }

    private String escapeLikeValue(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
                .replace("[", "\\[");
    }

    private int severityOrder(Alert alert) {
        return switch (alert.severity()) {
            case "ERROR" -> 0;
            case "WARNING" -> 1;
            default -> 2;
        };
    }
}
