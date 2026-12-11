package com.erp.online.project.application.dto;

import java.time.LocalDate;

public record ProjectListResponse(
   Long projectId,
    String projectNo,
    String projectName,
    Long customerId,
    String statusCode,
    LocalDate startDate,
    LocalDate targetCompletionDate
) {

}
