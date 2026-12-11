WITH instruction_totals AS (
    SELECT
        pid.PurchaseOrderDetail_ID,
        SUM(pid.ProcessingInstructionDetail_Quantity)
            AS InstructedQuantity
    FROM E_ProcessingInstructionDetail pid
    JOIN E_ProcessingInstruction pi
      ON pi.ProcessingInstruction_ID =
         pid.ProcessingInstruction_ID
    WHERE pi.ProcessingInstruction_StatusCode <> 'CANCELLED'
    GROUP BY pid.PurchaseOrderDetail_ID
),
production_totals AS (
    SELECT
        pid.PurchaseOrderDetail_ID,
        SUM(prd.ProductionReportDetail_GoodQuantity)
            AS GoodQuantity,
        SUM(prd.ProductionReportDetail_DefectQuantity)
            AS DefectQuantity
    FROM E_ProductionReportDetail prd
    JOIN E_ProductionReport pr
      ON pr.ProductionReport_ID = prd.ProductionReport_ID
    JOIN E_ProcessingInstructionDetail pid
      ON pid.ProcessingInstructionDetail_ID =
         prd.ProcessingInstructionDetail_ID
    WHERE pr.ProductionReport_StatusCode <> 'CANCELLED'
    GROUP BY pid.PurchaseOrderDetail_ID
),
delivery_totals AS (
    SELECT
        dsd.PurchaseOrderDetail_ID,
        SUM(dsd.DeliveryScheduleDetail_Quantity)
            AS ScheduledQuantity,
        MIN(ds.DeliverySchedule_Date)
            AS ScheduledDeliveryDate
    FROM E_DeliveryScheduleDetail dsd
    JOIN E_DeliverySchedule ds
      ON ds.DeliverySchedule_ID =
         dsd.DeliverySchedule_ID
    WHERE ds.DeliverySchedule_Status <> 'CANCELLED'
    GROUP BY dsd.PurchaseOrderDetail_ID
)
SELECT
    po.PurchaseOrder_ID,
    po.PurchaseOrder_No,
    project.Project_ID,
    project.Project_No,
    project.Project_Name,
    detail.PurchaseOrderDetail_UnitCode,
    SUM(detail.PurchaseOrderDetail_OrderedQuantity)
        AS OrderedQuantity,
    SUM(COALESCE(inst.InstructedQuantity, 0))
        AS InstructedQuantity,
    SUM(COALESCE(prod.GoodQuantity, 0))
        AS GoodQuantity,
    SUM(COALESCE(prod.DefectQuantity, 0))
        AS DefectQuantity,
    SUM(COALESCE(delivery.ScheduledQuantity, 0))
        AS ScheduledQuantity,
    MIN(detail.PurchaseOrderDetail_RequestedDeliveryDate)
        AS RequestedDeliveryDate
FROM E_PurchaseOrder po
JOIN M_Project project
  ON project.Project_ID = po.Project_ID
JOIN E_PurchaseOrderDetail detail
  ON detail.PurchaseOrder_ID = po.PurchaseOrder_ID
LEFT JOIN instruction_totals inst
  ON inst.PurchaseOrderDetail_ID =
     detail.PurchaseOrderDetail_ID
LEFT JOIN production_totals prod
  ON prod.PurchaseOrderDetail_ID =
     detail.PurchaseOrderDetail_ID
LEFT JOIN delivery_totals delivery
  ON delivery.PurchaseOrderDetail_ID =
     detail.PurchaseOrderDetail_ID
WHERE po.PurchaseOrder_StatusCode <> 'CANCELLED'
GROUP BY
    po.PurchaseOrder_ID,
    po.PurchaseOrder_No,
    project.Project_ID,
    project.Project_No,
    project.Project_Name,
    detail.PurchaseOrderDetail_UnitCode;