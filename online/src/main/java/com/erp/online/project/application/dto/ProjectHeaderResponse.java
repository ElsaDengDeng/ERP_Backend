package com.erp.online.project.application.dto;

import java.time.LocalDate;

public record ProjectHeaderResponse(
        Long projectId,
        String projectNumber,
        String projectName,
        String status,

        Long customerId,

        String customerName,

        LocalDate startDate,

        LocalDate plannedCompletionDate,

        Long personInChargeId,

        String personInChargeName) {

}
