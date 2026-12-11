package com.erp.online.purchaseorder.repository;

import com.erp.online.purchaseorder.domain.PurchaseOrder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    boolean existsByPurchaseOrderNo(String purchaseOrderNo);

    @EntityGraph(attributePaths = { "project", "supplier", "details", "details.product" })
    Optional<PurchaseOrder> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = { "project", "supplier" })
    Page<PurchaseOrder> findAll(Pageable pageable);

    @Query(value = """
            select new com.erp.online.purchaseorder.repository.PurchaseOrderListQueryRow(
                purchaseOrder.id,
                purchaseOrder.purchaseOrderNo,
                purchaseOrder.project.id,
                purchaseOrder.project.name,
                purchaseOrder.supplier.id,
                purchaseOrder.supplier.name,
                purchaseOrder.orderDate,
                purchaseOrder.currencyCode,
                purchaseOrder.status,
                min(detail.requestedDeliveryDate)
            )
            from PurchaseOrder purchaseOrder
            left join purchaseOrder.details detail
            group by
                purchaseOrder.id,
                purchaseOrder.purchaseOrderNo,
                purchaseOrder.project.id,
                purchaseOrder.project.name,
                purchaseOrder.supplier.id,
                purchaseOrder.supplier.name,
                purchaseOrder.orderDate,
                purchaseOrder.currencyCode,
                purchaseOrder.status
            """, countQuery = "select count(purchaseOrder) from PurchaseOrder purchaseOrder")
    Page<PurchaseOrderListQueryRow> findList(Pageable pageable);

    @Query(
        "SELECT COALESCE(SUM(d.orderedQuantity), 0) " +
        "FROM PurchaseOrderDetail d " +
        "WHERE d.purchaseOrder.project.id = :projectId"
    )
    BigDecimal sumQuantityByProjectId(@Param("projectId") Long projectId);

    @Query("""
            select count(detail)
            from PurchaseOrderDetail  detail
            where detail.sampleRequestDetail.request.id = :sampleRequestId
            """
    )
    long countDetailsBySampleRequestId(
        @Param("sampleRequestId") Long sampleRequestId
    );
}
