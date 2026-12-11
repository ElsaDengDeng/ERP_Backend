package com.erp.online.purchaseorder.application.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PurchaseOrderListPageResponse(
        List<PurchaseOrderListResponse> content,
        int number,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    public static PurchaseOrderListPageResponse from(Page<PurchaseOrderListResponse> page) {
        return new PurchaseOrderListPageResponse(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast());
    }
}
