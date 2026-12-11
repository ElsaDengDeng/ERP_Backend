package com.erp.online.project.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.erp.online.project.application.ProjectQueryService;
import com.erp.online.project.application.dto.ProjectDetailResponse;
import com.erp.online.project.application.dto.ProjectListPageResponse;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectQueryService service;
    public ProjectController(ProjectQueryService service) {
        this.service = service;
    }

    @GetMapping("/{projectId}/detail")
    public ResponseEntity<ProjectDetailResponse> getProjectDetail(@PathVariable Long projectId) {

        return ResponseEntity.ok(service.getProjectDetail(projectId));
    }

    @GetMapping
    public ProjectListPageResponse findAll(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(pageable);
    }
}

