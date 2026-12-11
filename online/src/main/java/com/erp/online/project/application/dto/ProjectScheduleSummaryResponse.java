package com.erp.online.project.application.dto;

import java.time.LocalDate;

public record ProjectScheduleSummaryResponse(
        LocalDate processingStartDate,
        LocalDate processingPlannedCompletionDate,
        LocalDate plannedDeliveryDate) {
} 
