package com.erp.online.deliveryschedule.repository;

import java.time.LocalDate;

import com.erp.online.deliveryschedule.domain.DeliveryScheduleStatus;

public record DeliveryScheduleListQueryRow(
    Long id, 
    String scheduleNo,
    Long processingInstructionId,
    LocalDate scheduleDate, 
    String destinationName, 
    String destinationAddress, 
    DeliveryScheduleStatus status, 
    String remarks) {
}
