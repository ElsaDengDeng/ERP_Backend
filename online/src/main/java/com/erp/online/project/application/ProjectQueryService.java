package com.erp.online.project.application;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.project.application.dto.ProjectDetailResponse;
import com.erp.online.project.application.dto.ProjectHeaderResponse;
import com.erp.online.project.application.dto.ProjectListPageResponse;
import com.erp.online.project.repository.ProjectDetailQueryRepository;
import com.erp.online.project.repository.ProjectListQueryRepository;

import jakarta.persistence.EntityNotFoundException;

@Service
@Transactional(readOnly = true)
public class ProjectQueryService {
        private final ProjectDetailQueryRepository queryDetailRepository;
        private final ProjectListQueryRepository queryListRepository;
        
        public ProjectQueryService(ProjectDetailQueryRepository queryDetailRepository,
                        ProjectListQueryRepository listQueryRepository) {
                this.queryDetailRepository = queryDetailRepository;
                this.queryListRepository = listQueryRepository;
        }

        public ProjectDetailResponse getProjectDetail(Long projectId) {

                ProjectHeaderResponse header = queryDetailRepository.findHeader(projectId).orElseThrow(
                                () -> new EntityNotFoundException("Project not found. projectId=" + projectId));

                return new ProjectDetailResponse(header, queryDetailRepository.findProgress(projectId),
                                queryDetailRepository.findQuantitySummary(projectId),
                                queryDetailRepository.findScheduleSummary(projectId),
                                queryDetailRepository.findTabSummary(projectId));

        }

        public ProjectListPageResponse findAll(Pageable pageable) {
                return ProjectListPageResponse.from(queryListRepository.findProjectList(pageable));
        }
}
