package com.erp.online.deliveryschedule.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DeliveryScheduleResponse(
    Long deliveryScheduleId,
    String scheduleNo,
    Long processingInstructionId,
    LocalDate scheduleDate,
    String destinationName,
    String destinationAddress,
    String status,
    String remarks,
    List<Detail> details
) {
    public record Detail(
        Long deliveryScheduleDetailId,
        Integer lineNo,
        Long processingInstructionDetailId,
        BigDecimal scheduledQuantity,
        String unitCode,
        String detailRemarks
    ) {
    }
}
