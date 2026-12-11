package com.erp.online.accounting.journal.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

import com.erp.online.accounting.journal.domain.AccountingEvent;

import jakarta.persistence.LockModeType;

public interface AccountingEventRepository extends JpaRepository<AccountingEvent, Long> {
    @Query("SELECT e.id from AccountingEvent e WHERE e.status in :statuses and e.attempts<:maxAttempts order by e.id")
    List<Long> findRetryableIds(@Param("statuses") List<AccountingEvent.Status> statuses,
            @Param("maxAttempts") int maxAttempts, org.springframework.data.domain.Pageable pageable);

    Optional<AccountingEvent> findByRequestKey(UUID key);

    Optional<AccountingEvent> findBySourceTypeAndSourceIdAndEventTypeAndEventVersion(String sourceType, Long sourceId,
            String eventType, long eventVersion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from AccountingEvent e where e.id=:id")
    Optional<AccountingEvent> findForUpdate(@Param("id") Long id);
}
