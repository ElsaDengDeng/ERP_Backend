package com.erp.online.estimateSampleRequest.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequest;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequestDetail;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.workflow.application.WorkflowEngine;
import com.erp.online.workflow.domain.WorkflowInstance;
import com.erp.online.workflow.repository.WorkflowInstanceRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

class SampleRequestWorkflowRecoveryServiceTest {
    private final EntityManager entities = mock(EntityManager.class);
    private final WorkflowInstanceRepository instances = mock(WorkflowInstanceRepository.class);
    private final PurchaseOrderRepository orders = mock(PurchaseOrderRepository.class);
    private final WorkflowEngine engine = mock(WorkflowEngine.class);
    private final SampleRequestWorkflowRecoveryService service =
            new SampleRequestWorkflowRecoveryService(entities, instances, orders, engine);
    private final EstimateSampleRequest source = mock(EstimateSampleRequest.class);

    @BeforeEach
    void setup() {
        when(entities.find(EstimateSampleRequest.class, 25L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(source);
        when(source.getStatusCode()).thenReturn("DRAFT");
        when(source.getDetails()).thenReturn(List.of(mock(EstimateSampleRequestDetail.class)));
    }

    @Test
    void startsOnlyTheMissingDocumentWorkflow() {
        assertTrue(service.recover(25L));
        verify(engine).startWorkflow("SAMPLE_REQUEST", 25L);
    }

    @Test
    void leavesExistingWorkflowUntouched() {
        when(instances.findByBusinessTypeAndBusinessId("SAMPLE_REQUEST", 25L))
                .thenReturn(Optional.of(mock(WorkflowInstance.class)));
        assertFalse(service.recover(25L));
        verifyNoInteractions(engine, orders);
    }

    @Test
    void refusesToRestartAnAlreadyOrderedDocument() {
        when(orders.countDetailsBySampleRequestId(25L)).thenReturn(1L);
        assertThrows(RuntimeException.class, () -> service.recover(25L));
        verifyNoInteractions(engine);
    }

    @Test
    void refusesCancelledAndEmptyDocuments() {
        when(source.getStatusCode()).thenReturn("CANCELLED");
        assertThrows(RuntimeException.class, () -> service.recover(25L));
        when(source.getStatusCode()).thenReturn("DRAFT");
        when(source.getDetails()).thenReturn(List.of());
        assertThrows(RuntimeException.class, () -> service.recover(25L));
        verifyNoInteractions(engine);
    }

    @Test
    void rejectsInvalidOrMissingIds() {
        assertThrows(IllegalArgumentException.class, () -> service.recover(0L));
        assertThrows(RuntimeException.class, () -> service.recover(99L));
        verifyNoInteractions(engine);
    }
}
