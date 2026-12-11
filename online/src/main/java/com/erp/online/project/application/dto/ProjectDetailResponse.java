package com.erp.online.project.application.dto;


import java.util.List;

public record ProjectDetailResponse(
        ProjectHeaderResponse project,

        ProjectProgressResponse progress,

        ProjectQuantitySummaryResponse quantitySummary,
        ProjectScheduleSummaryResponse schedule,
        List<ProjectTabSummaryResponse> tabs) {

}
