package com.erp.online.accounting.journal.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.erp.online.accounting.journal.domain.Journal;

import jakarta.persistence.LockModeType;

public interface JournalRepository extends JpaRepository<Journal, Long> {

  boolean existsByJournalNo(String journalNo);

  @EntityGraph(attributePaths = "lines")
  Optional<Journal> findWithDetailsById(Long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select j from Journal j where j.id=:id")
  Optional<Journal> findForUpdate(@Param("id") Long id);

  Optional<Journal> findByOriginalJournalId(Long originalJournalId);

  @Query(value = """
          select new com.erp.online.accounting.journal.repository.JournalListQueryRow(
        j.id,j.journalNo,j.documentDate,j.postingDate,j.description,j.status,j.approvalStatus,j.financialRevision,
        j.sourceType,coalesce(sum(l.debit),0),coalesce(sum(l.credit),0))
      from Journal j left join j.lines l
      group by j.id,j.journalNo,j.documentDate,j.postingDate,j.description,j.status,j.approvalStatus,j.financialRevision,j.sourceType
      """, countQuery = "select count(j) from Journal j")
  Page<JournalListQueryRow> findList(Pageable pageable);
}
