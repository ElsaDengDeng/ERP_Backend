package com.erp.online.deliveryschedule.application.dto;

import java.time.LocalDate;

public record DeliveryScheduleListResponse(
    Long deliveryScheduleId,
    String scheduleNo,
    Long processingInstructionId,
    LocalDate scheduleDate,
    String destinationName,
    String destinationAddress,
    String statusCode,
    String remarks
) {
}
