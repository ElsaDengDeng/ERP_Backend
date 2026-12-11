package com.erp.online.processinginstruction.application.dto;

import java.util.List;

import org.springframework.data.domain.Page;

public record ProcessingInstructionListPageResponse(
    List<ProcessingInstructionListResponse> content,
    int number,
    int size,
    long totalElements,
    int totalPage,
    boolean first,
    boolean last
) {
    public static ProcessingInstructionListPageResponse from(Page<ProcessingInstructionListResponse> page) {
        return new ProcessingInstructionListPageResponse(
            page.getContent(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isFirst(),
            page.isLast()
        );
    }
}
