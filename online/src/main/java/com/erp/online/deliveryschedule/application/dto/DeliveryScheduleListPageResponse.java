package com.erp.online.deliveryschedule.application.dto;

import java.util.List;

import org.springframework.data.domain.Page;

public record DeliveryScheduleListPageResponse(List<DeliveryScheduleListResponse> content, int number, int size,
        long totalElements, int totalPage, boolean first, boolean last) {
    public static DeliveryScheduleListPageResponse from(Page<DeliveryScheduleListResponse> page) {
        return new DeliveryScheduleListPageResponse(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isFirst(), page.isLast());
    }
}
