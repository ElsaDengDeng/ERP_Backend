package com.erp.online.project.repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.erp.online.project.application.dto.ProjectHeaderResponse;
import com.erp.online.project.application.dto.ProjectProgressResponse;
import com.erp.online.project.application.dto.ProjectProgressStepResponse;
import com.erp.online.project.application.dto.ProjectQuantitySummaryResponse;
import com.erp.online.project.application.dto.ProjectScheduleSummaryResponse;
import com.erp.online.project.application.dto.ProjectTabSummaryResponse;
import com.erp.online.project.application.dto.ProjectTabType;

import org.springframework.stereotype.Repository;

@Repository
public class ProjectDetailQueryRepository {
    private static final String HEADER_SQL = """
            SELECT
                project.Project_ID,
                project.Project_No,
                project.Project_Name,
                project.Project_StatusCode,
                customer.Customer_ID,
                customer.Customer_Name,
                project.Project_StartDate,
                project.Project_TargetCompletionDate
            FROM M_Project project
            INNER JOIN M_Customer customer ON project.Customer_ID = customer.Customer_id
            WHERE project.Project_ID = :projectId
            """;

    private static final String QUANTITY_SQL = """
            WITH ordered AS (
                SELECT SUM(detail.PurchaseOrderDetail_OrderedQuantity) AS quantity
                FROM E_PurchaseOrder purchaseOrder
                INNER JOIN E_PurchaseOrderDetail detail
                    ON detail.PurchaseOrder_ID = purchaseOrder.PurchaseOrder_ID
                WHERE purchaseOrder.Project_ID = :projectId
                    AND purchaseOrder.PurchaseOrder_StatusCode <> 'CANCELLED'
            ),
            instructed AS (
                SELECT SUM(detail.ProcessingInstructionDetail_Quantity) AS quantity
                FROM E_ProcessingInstruction  instruction
                INNER JOIN E_PurchaseOrder purchaseOrder
                    ON purchaseOrder.PurchaseOrder_ID  = instruction.PurchaseOrder_ID
                INNER JOIN E_ProcessingInstructionDetail detail
                    ON detail.ProcessingInstruction_ID = instruction.ProcessingInstruction_ID
                WHERE purchaseOrder.Project_ID = :projectId
                    AND purchaseOrder.PurchaseOrder_StatusCode  <> 'CANCELLED'
                    AND instruction.ProcessingInstruction_StatusCode  <> 'CANCELLED'
            ),
            produced AS (
                SELECT SUM(detail.ProductionReportDetail_GoodQuantity) AS goodQuantity,
                       SUM(detail.ProductionReportDetail_DefectQuantity) AS defectiveQuantity
                FROM E_ProductionReport report
                INNER JOIN E_ProductionReportDetail detail
                    ON detail.ProductionReport_ID = report.ProductionReport_ID
                INNER JOIN E_ProcessingInstruction instruction
                    ON instruction.ProcessingInstruction_ID = report.ProcessingInstruction_ID
                INNER JOIN E_PurchaseOrder purchaseOrder
                    ON purchaseOrder.PurchaseOrder_ID = instruction.PurchaseOrder_ID
                WHERE purchaseOrder.Project_ID = :projectId
                    AND report.ProductionReport_StatusCode <> 'CANCELLED'
                    AND instruction.ProcessingInstruction_StatusCode <> 'CANCELLED'
                    AND purchaseOrder.PurchaseOrder_StatusCode <> 'CANCELLED'
            )
            SELECT
                COALESCE(ordered.quantity, 0) AS orderedQuantity,
                COALESCE(instructed.quantity, 0) AS instructedQuantity,
                COALESCE(produced.goodQuantity, 0) AS producedQuantity,
                COALESCE(produced.defectiveQuantity, 0) AS defectiveQuantity
            FROM ordered
            CROSS JOIN instructed
            CROSS JOIN produced
            """;

    private static final String SCHEDULE_SQL = """
            SELECT
                MIN(instruction.ProcessingInstruction_PlannedStartDate) AS processingStartDate,
                MAX(instruction.ProcessingInstruction_PlannedEndDate) AS processingPlannedCompletionDate,
                MIN(schedule.DeliverySchedule_Date) AS plannedDeliveryDate
            FROM E_PurchaseOrder purchaseOrder
            LEFT JOIN E_ProcessingInstruction instruction
                ON instruction.PurchaseOrder_ID = purchaseOrder.PurchaseOrder_ID
                AND instruction.ProcessingInstruction_StatusCode <> 'CANCELLED'
            LEFT JOIN E_DeliverySchedule schedule
                ON schedule.PurchaseOrder_ID  = purchaseOrder.PurchaseOrder_ID
                AND schedule.DeliverySchedule_Status <> 'CANCELLED'
            WHERE purchaseOrder.Project_ID = :projectId
                AND purchaseOrder.PurchaseOrder_StatusCode <> 'CANCELLED'
            """;

    private static final String PROGRESS_SQL = """
            SELECT
                currentNode.WorkflowNode_Code AS currentStage,
                node.WorkflowNode_Code AS stepCode,
                node.WorkflowNode_Name AS stepLabel,
                node.WorkflowNode_DisplayOrder AS displayOrder,
                CASE
                    WHEN node.WorkflowNode_DisplayOrder <
                        currentNode.WorkflowNode_DisplayOrder
                        THEN 'COMPLETED'
                    WHEN node.WorkflowNode_ID = currentNode.WorkflowNode_ID
                        THEN 'CURRENT'
                    ELSE 'PENDING'
                END AS stepStatus
            FROM F_WorkflowInstance instance
            INNER JOIN F_WorkflowNode currentNode
                ON currentNode.WorkflowNode_ID = instance.CurrentNode_ID
            INNER JOIN F_WorkflowNode node
                ON node.WorkflowDefinition_ID  = instance.WorkflowDefinition_ID
            WHERE instance.WorkflowInstance_BusinessType  = 'PROJECT'
                AND instance.WorkflowInstance_BusinessId  = :projectId
            ORDER BY node.WorkflowNode_DisplayOrder
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ProjectDetailQueryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<ProjectHeaderResponse> findHeader(Long projectId) {
        List<ProjectHeaderResponse> rows = jdbcTemplate.query(
                HEADER_SQL,
                parameters(projectId),
                (resultSet, rowNumber) -> new ProjectHeaderResponse(
                        resultSet.getLong("Project_ID"),
                        resultSet.getString("Project_No"),
                        resultSet.getString("Project_Name"),
                        resultSet.getString("Project_StatusCode"),
                        resultSet.getLong("Customer_ID"),
                        resultSet.getString("Customer_Name"),
                        resultSet.getObject("Project_StartDate", LocalDate.class),
                        resultSet.getObject("Project_TargetCompletionDate", LocalDate.class),
                        null,
                        null));

        return rows.stream().findFirst();
    }

    public ProjectQuantitySummaryResponse findQuantitySummary(Long projectId) {
        return jdbcTemplate.queryForObject(
                QUANTITY_SQL,
                parameters(projectId),
                (resultSet, rowNumber) -> {
                    BigDecimal ordered = decimal(resultSet, "orderedQuantity");
                    BigDecimal instructed = decimal(resultSet, "instructedQuantity");
                    BigDecimal good = decimal(resultSet, "producedQuantity");
                    BigDecimal defective = decimal(resultSet, "defectiveQuantity");
                    BigDecimal remaining = ordered.subtract(good).max(BigDecimal.ZERO);
                    return new ProjectQuantitySummaryResponse(ordered, instructed, good, defective, remaining);
                });
    }

    public ProjectScheduleSummaryResponse findScheduleSummary(Long projectId) {
        return jdbcTemplate.queryForObject(
                SCHEDULE_SQL,
                parameters(projectId),
                (resultSet, rowNumber) -> new ProjectScheduleSummaryResponse(
                        date(resultSet, "processingStartDate"),
                        date(resultSet, "processingPlannedCompletionDate"),
                        date(resultSet, "plannedDeliveryDate")));
    }

    public ProjectProgressResponse findProgress(Long projectId) {
        List<ProgressRow> rows = jdbcTemplate.query(
                PROGRESS_SQL,
                parameters(projectId),
                (resultSet, rowNumber) -> new ProgressRow(
                        resultSet.getString("currentStage"),
                        new ProjectProgressStepResponse(
                                resultSet.getString("stepCode"),
                                resultSet.getString("stepLabel"),
                                resultSet.getString("stepStatus"),
                                resultSet.getInt("displayOrder"))));

        if (rows.isEmpty()) {
            return new ProjectProgressResponse(
                    null,
                    List.of());
        }

        return new ProjectProgressResponse(
                rows.getFirst().currentStage(),
                rows.stream()
                        .map(ProgressRow::step)
                        .toList());

    }

    public List<ProjectTabSummaryResponse> findTabSummary(Long projectId) {
        return List.of(
                tab(
                        ProjectTabType.ESTIMATE_REQUEST,
                        "見積依頼",
                        count("""
                                SELECT COUNT(*)
                                FROM E_EstimateSampleRequest
                                WHERE Project_ID = :projectId
                                """, projectId)),
                tab(
                        ProjectTabType.PURCHASE_ORDER,
                        "製品発注書",
                        count("""
                                SELECT COUNT(*)
                                FROM E_PurchaseOrder
                                WHERE Project_ID = :projectId
                                    AND PurchaseOrder_StatusCode <> 'CANCELLED'
                                """, projectId)),
                tab(
                        ProjectTabType.PROCESSING_INSTRUCTION,
                        "加工指示",
                        count("""
                                SELECT COUNT(*)
                                FROM E_ProcessingInstruction  instruction
                                INNER JOIN E_PurchaseOrder  purchaseOrder
                                    ON purchaseOrder.PurchaseOrder_ID  = instruction.PurchaseOrder_ID
                                WHERE purchaseOrder.Project_ID  = :projectId
                                    AND instruction.ProcessingInstruction_StatusCode <> 'CANCELLED'
                                """, projectId)),
                tab(
                        ProjectTabType.PRODUCTION_REPORT,
                        "生産報告",
                        count("""
                                SELECT COUNT(*)
                                FROM E_ProductionReport  report
                                INNER JOIN E_ProcessingInstruction  instruction
                                    ON instruction.ProcessingInstruction_ID  = report.ProcessingInstruction_ID
                                INNER JOIN E_PurchaseOrder  purchaseOrder
                                    ON purchaseOrder.PurchaseOrder_ID  = instruction.PurchaseOrder_ID
                                WHERE purchaseOrder.Project_ID  = :projectId
                                    AND report.ProductionReport_StatusCode <> 'CANCELLED'
                                """, projectId)),
                tab(
                        ProjectTabType.DELIVERY_SCHEDULE,
                        "納品予定",
                        count("""
                                SELECT COUNT(*)
                                FROM E_DeliverySchedule schedule
                                INNER JOIN E_PurchaseOrder  purchaseOrder
                                    ON purchaseOrder.PurchaseOrder_ID  = schedule.PurchaseOrder_ID
                                WHERE purchaseOrder.Project_ID  = :projectId
                                    AND schedule.DeliverySchedule_Status <> 'CANCELLED'
                                """, projectId)));

    }

    private long count(String sql, Long projectId) {
        Long value = jdbcTemplate.queryForObject(sql, parameters(projectId), Long.class);
        return value == null ? 0L : value;
    }

    private ProjectTabSummaryResponse tab(ProjectTabType type, String label, long count) {
        return new ProjectTabSummaryResponse(
                type,
                label,
                count);
    }

    private MapSqlParameterSource parameters(Long projectId) {
        return new MapSqlParameterSource(
                "projectId", projectId);
    }

    private BigDecimal decimal(ResultSet resultSet, String column) throws SQLException {
        BigDecimal value = resultSet.getBigDecimal(column);
        return value == null ? BigDecimal.ZERO : value;
    }

    private LocalDate date(ResultSet resultSet, String column) throws SQLException {
        return resultSet.getObject(column, LocalDate.class);
    }

    private record ProgressRow(
            String currentStage,
            ProjectProgressStepResponse step
    ) {
    }

}
