package com.erp.online.metadata.controller;

import com.erp.online.metadata.application.LayoutMetadataService;
import com.erp.online.metadata.application.dto.LayoutMetadataResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metadata/layouts")
public class LayoutMetadataController {
    private final LayoutMetadataService layoutMetadataService;
    private final com.erp.online.security.AuthorizationService authorization;

    public LayoutMetadataController(LayoutMetadataService layoutMetadataService, com.erp.online.security.AuthorizationService authorization) {
        this.authorization = authorization;
        this.layoutMetadataService = layoutMetadataService;
    }

    @GetMapping("/{layoutKey}")
    public LayoutMetadataResponse findByLayoutKey(@PathVariable String layoutKey) {
        if ("PURCHASE_ORDER_LIST".equals(layoutKey) || "PURCHASE_ORDER_DETAIL".equals(layoutKey)) {
            authorization.requireFeature("purchase_order", "read");
        } else {
            String resource=switch(layoutKey) {
                case "PRODUCTION_DASHBOARD" -> "production_dashboard";
                case "PROJECT_LIST","PROJECT_DETAIL" -> "project";
                case "SAMPLE_REQUEST_LIST","SAMPLE_REQUEST_DETAIL","SAMPLE_REQUEST_CREATE",
                     "SAMPLE_REQUEST_CREATE_HEADER","SAMPLE_REQUEST_CREATE_DETAIL" -> "sample_request";
                case "PURCHASE_ORDER_FROM_SAMPLE_CREATE" -> "purchase_order";
                case "PROCESSING_INSTRUCTION_LIST","PROCESSING_INSTRUCTION_DETAIL","PROCESSING_INSTRUCTION_CREATE" -> "processing_instruction";
                case "DELIVERY_SCHEDULE_LIST","DELIVERY_SCHEDULE_DETAIL","DELIVERY_SCHEDULE_CREATE" -> "delivery_schedule";
                case "PRODUCTION_REPORT_LIST","PRODUCTION_REPORT_DETAIL","PRODUCTION_REPORT_CREATE" -> "production_report";
                case "ACCOUNTING_JOURNAL_LIST","ACCOUNTING_JOURNAL_DETAIL","ACCOUNTING_JOURNAL_EDIT" -> "journal";
                case "CUSTOMER_LIST","CUSTOMER_DETAIL","SUPPLIER_LIST","SUPPLIER_DETAIL",
                     "FACTORY_LIST","FACTORY_DETAIL","PRODUCT_LIST","PRODUCT_DETAIL" -> "master";
                default -> throw new org.springframework.security.access.AccessDeniedException("未対応のレイアウトです。");
            };
            authorization.requireLegacy(resource,"read");
        }
        return layoutMetadataService.findByLayoutKey(layoutKey);
    }
}
