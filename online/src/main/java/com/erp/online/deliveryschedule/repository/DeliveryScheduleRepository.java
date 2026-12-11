package com.erp.online.deliveryschedule.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.erp.online.deliveryschedule.domain.DeliverySchedule;

public interface DeliveryScheduleRepository extends JpaRepository<DeliverySchedule, Long> {
    boolean existsByDeliveryScheduleNo(String deliveryScheduleNo);

    @EntityGraph(attributePaths = { "ProcessingInstruction", "details", "details.processingInstructionDetail" })
    Optional<DeliverySchedule> findWithDetailsById(Long id);

    @Query(value = """
            SELECT new com.erp.online.deliveryschedule.repository.DeliveryScheduleListQueryRow(
                d.id,
                d.scheduleNo,
                d.processingInstruction.id,
                d.scheduleDate,
                d.destinationName,
                d.destinationAddress,
                d.status,
                d.remarks
            )
            FROM DeliverySchedule d
            """, countQuery = """
            SELECT COUNT(d)
            FROM DeliverySchedule d
            """)
    Page<DeliveryScheduleListQueryRow> findList(Pageable pageable);
}
