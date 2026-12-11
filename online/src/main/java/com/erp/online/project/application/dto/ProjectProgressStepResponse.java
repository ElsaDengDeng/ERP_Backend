package com.erp.online.project.application.dto;

public record ProjectProgressStepResponse(
        String code,

        String label,

        String status,

        int displayOrder) {
}
