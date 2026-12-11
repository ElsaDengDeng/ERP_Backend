package com.erp.online.security;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class WorkflowBusinessAuthorizationTest {
    @Test void productionTransitionsRequireSourceReadAndTargetOperation() {
        var auth=mock(AuthorizationService.class); var po=mock(PurchaseOrderAuthorization.class);
        var access=new WorkflowBusinessAuthorization(auth,po);
        access.requireAction("SAMPLE_REQUEST",1,"CREATE_PURCHASE_ORDER");
        verify(auth).requireLegacy("sample_request","read"); verify(auth).requireLegacy("purchase_order","create");
        access.requireAction("PURCHASE_ORDER",2,"CREATE_PROCESSING_INSTRUCTION");
        verify(po).require(2,"read",false); verify(auth).requireLegacy("processing_instruction","create");
        access.requireAction("PRODUCTION_REPORT",3,"COMPLETE");
        verify(auth).requireLegacy("production_report","complete");
    }
    @Test void scopedPurchaseOrderApprovalRetainsItsExistingCheck() {
        var auth=mock(AuthorizationService.class); var po=mock(PurchaseOrderAuthorization.class);
        new WorkflowBusinessAuthorization(auth,po).requireAction("PURCHASE_ORDER",2,"APPROVE_ORDER");
        verify(po).require(2,"approve",true); verifyNoInteractions(auth);
    }
    @Test void unknownBusinessOrActionCannotUseLegacyAccessAsWildcard() {
        var auth=mock(AuthorizationService.class); var po=mock(PurchaseOrderAuthorization.class);
        var access=new WorkflowBusinessAuthorization(auth,po);
        assertThrows(AccessDeniedException.class,()->access.requireRead("UNKNOWN",1));
        assertThrows(AccessDeniedException.class,()->access.requireAction("SAMPLE_REQUEST",1,"DELETE_ALL"));
        verifyNoInteractions(auth,po);
    }
}
