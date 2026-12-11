package com.erp.online.project.application.dto;

public record ProjectTabSummaryResponse(
        ProjectTabType tabType,
        String label,
        Long count) {

}
