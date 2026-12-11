package com.erp.online.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import com.erp.online.purchaseorder.application.PurchaseOrderService;
import com.erp.online.purchaseorder.domain.PurchaseOrderDomainService;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.workflow.application.*;
import com.erp.online.workflow.application.dto.WorkflowActionRequest;
import com.erp.online.workflow.domain.*;
import com.erp.online.workflow.repository.*;

class BusinessSecurityBoundaryTest {
    @Test void directApprovalRejectsBeforeLoadingOrModifyingBusinessEntity() {
        var repository=mock(PurchaseOrderRepository.class);
        var engine=mock(WorkflowEngine.class);
        var access=mock(PurchaseOrderAuthorization.class);
        doThrow(new AccessDeniedException("denied")).when(access).require(7,"approve",true);
        var service=new PurchaseOrderService(repository,mock(PurchaseOrderDomainService.class),engine,
            mock(WorkflowDefinitionRepository.class),mock(WorkflowDefinitionValidator.class),mock(AuthorizationService.class),access);
        assertThrows(AccessDeniedException.class,()->service.approve(7L,null,"FORGED_ADMIN"));
        verifyNoInteractions(repository,engine);
    }
    @Test void workflowApprovalCannotBypassDataAuthorization() {
        var repository=mock(WorkflowInstanceRepository.class);
        var instance=mock(WorkflowInstance.class);
        when(repository.findForUpdateById(1L)).thenReturn(Optional.of(instance));
        when(instance.getBusinessType()).thenReturn("PURCHASE_ORDER"); when(instance.getBusinessId()).thenReturn(7L);
        var access=mock(PurchaseOrderAuthorization.class);
        doThrow(new AccessDeniedException("denied")).when(access).require(7,"approve",true);
        var engine=mock(WorkflowEngine.class);
        var service=new WorkflowCommandService(repository,engine,mock(WorkflowRuntimeService.class),access,mock(AuthorizationService.class));
        assertThrows(AccessDeniedException.class,()->service.execute(1L,"APPROVE_ORDER",WorkflowActionRequest.empty(),"FORGED_ADMIN"));
        verifyNoInteractions(engine);
    }
    @Test void workflowUsesAuthenticatedActorAndRejectsUnmappedActions() {
        var repository=mock(WorkflowInstanceRepository.class);
        var instance=mock(WorkflowInstance.class);
        when(repository.findForUpdateById(1L)).thenReturn(Optional.of(instance));
        when(instance.getId()).thenReturn(1L); when(instance.getBusinessType()).thenReturn("PURCHASE_ORDER");
        when(instance.getBusinessId()).thenReturn(7L);
        var engine=mock(WorkflowEngine.class); var user=mock(AuthorizationService.class);
        when(user.currentUser()).thenReturn(new ErpPrincipal(2,"ACTUAL_USER","利用者","v1"));
        var service=new WorkflowCommandService(repository,engine,mock(WorkflowRuntimeService.class),mock(PurchaseOrderAuthorization.class),user);
        assertThrows(AccessDeniedException.class,()->service.execute(1L,"CUSTOM_ADMIN_ACTION",WorkflowActionRequest.empty(),"FORGED_ADMIN"));
        verifyNoInteractions(engine);
        service.execute(1L,"APPROVE_ORDER",WorkflowActionRequest.empty(),"FORGED_ADMIN");
        var context=ArgumentCaptor.forClass(WorkflowExecutionContext.class);
        verify(engine).executeTransition(eq(1L),eq("APPROVE_ORDER"),context.capture());
        assertEquals("ACTUAL_USER",context.getValue().executedBy());
    }
}
