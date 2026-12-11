package com.erp.online.project.application.dto;

import java.math.BigDecimal;

public record ProjectQuantitySummaryResponse(
        BigDecimal orderedQuantity,

        BigDecimal processingInstructionQuantity,

        BigDecimal goodQuantity,

        BigDecimal defectiveQuantity,

        BigDecimal remainingQuantity) {
}
