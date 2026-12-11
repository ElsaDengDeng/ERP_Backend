package com.erp.online.estimateSampleRequest.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EstimateSampleRequestResponse(
    Long id,
    String requestNo,
    Long projectId,
    String projectName,
    Long supplierId,
    String supplierName,
    LocalDate requestDate,
    LocalDate dueDate,
    String typeCode,
    String statusCode,
    String remarks,
    List<Detail> details
) {
    public record Detail(
        Long id,
        Integer lineNo,
        Long productId,
        String productCode,
        String productName,
        BigDecimal requestQuantity,
        BigDecimal sampleQuantity,
        String unitCode,
        BigDecimal targetUnitPrice,
        String specification
    ) {
    }

    public record ListItem(
        Long id,
        String requestNo,
        String projectName,
        String supplierName,
        LocalDate requestDate,
        LocalDate dueDate,
        String statusCode
    ) {
    }
} 