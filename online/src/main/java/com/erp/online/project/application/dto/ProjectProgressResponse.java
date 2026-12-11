package com.erp.online.project.application.dto;

import java.util.List;

public record ProjectProgressResponse(
        String currentStage,

        List<ProjectProgressStepResponse> steps) {
}