package com.erp.online.project.application.dto;

import java.util.List;

import org.springframework.data.domain.Page;


public record ProjectListPageResponse(
    List<ProjectListResponse> content,
    int number,
    int size,
    long totalElements,
    int totalPages
) {
    public static ProjectListPageResponse from(Page<ProjectListResponse> page) {
        return new ProjectListPageResponse(
            page.getContent(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages()
        );
    }
}
