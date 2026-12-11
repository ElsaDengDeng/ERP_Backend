package com.erp.online.project.repository;

import com.erp.online.master.domain.Project;
import com.erp.online.project.application.dto.ProjectListResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProjectListQueryRepository
        extends JpaRepository<Project, Long> {

    @Query(
        value = """
            SELECT new com.erp.online.project.application.dto.ProjectListResponse(
                p.id, p.code, p.name, p.customerId,
                p.statusCode, p.startDate, p.targetCompletionDate
            )
            FROM Project p
            """,
        countQuery = "SELECT COUNT(p) FROM Project p"
    )
    Page<ProjectListResponse> findProjectList(Pageable pageable);
}