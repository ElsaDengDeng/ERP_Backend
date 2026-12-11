package com.erp.online.security;

import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class WorkflowBusinessAuthorization {
    private static final Map<String,String> RESOURCES=Map.of(
        "PROJECT","project","SAMPLE_REQUEST","sample_request","PURCHASE_ORDER","purchase_order",
        "PROCESSING_INSTRUCTION","processing_instruction","DELIVERY_SCHEDULE","delivery_schedule",
        "PRODUCTION_REPORT","production_report","JOURNAL","journal");
    private final AuthorizationService authorization;
    private final PurchaseOrderAuthorization purchaseOrders;
    public WorkflowBusinessAuthorization(AuthorizationService authorization,PurchaseOrderAuthorization purchaseOrders) {
        this.authorization=authorization; this.purchaseOrders=purchaseOrders;
    }
    public void requireRead(String type,long id) {
        if ("PURCHASE_ORDER".equals(type)) purchaseOrders.require(id,"read",false);
        else authorization.requireLegacy(resource(type),"read");
    }
    public void requireAction(String type,long id,String action) {
        if ("PURCHASE_ORDER".equals(type) && "APPROVE_ORDER".equals(action)) {
            purchaseOrders.require(id,"approve",true); return;
        }
        String target=switch(type+":"+action) {
            case "SAMPLE_REQUEST:CREATE_PURCHASE_ORDER" -> "purchase_order";
            case "PURCHASE_ORDER:CREATE_PROCESSING_INSTRUCTION" -> "processing_instruction";
            case "PROCESSING_INSTRUCTION:CREATE_DELIVERY_SCHEDULE" -> "delivery_schedule";
            case "DELIVERY_SCHEDULE:CREATE_PRODUCTION_REPORT" -> "production_report";
            case "PRODUCTION_REPORT:COMPLETE" -> "production_report";
            default -> throw new AccessDeniedException("未対応のワークフロー操作です。");
        };
        requireRead(type,id);
        authorization.requireLegacy(target,"COMPLETE".equals(action)?"complete":"create");
    }
    private String resource(String type) {
        String result=RESOURCES.get(type);
        if(result==null) throw new AccessDeniedException("未対応の業務です。");
        return result;
    }
}
