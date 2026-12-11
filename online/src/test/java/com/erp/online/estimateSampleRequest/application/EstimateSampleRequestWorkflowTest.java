package com.erp.online.estimateSampleRequest.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import com.erp.online.estimateSampleRequest.application.dto.EstimateSampleRequestRequest;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequest;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequestDomainService;
import com.erp.online.estimateSampleRequest.repository.EstimateSampleRequestRepository;
import com.erp.online.master.domain.Product;
import com.erp.online.master.domain.Project;
import com.erp.online.master.domain.Supplier;
import com.erp.online.workflow.application.WorkflowEngine;

import jakarta.persistence.EntityManager;

class EstimateSampleRequestWorkflowTest {
    private final EstimateSampleRequestRepository repository = mock(EstimateSampleRequestRepository.class);
    private final EntityManager entities = mock(EntityManager.class);
    private final WorkflowEngine engine = mock(WorkflowEngine.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<WorkflowEngine> provider = mock(ObjectProvider.class);
    private final EstimateSampleRequestService service = new EstimateSampleRequestService(repository,
            mock(EstimateSampleRequestDomainService.class), entities, provider);
    private final EstimateSampleRequest saved = mock(EstimateSampleRequest.class);
    private final EstimateSampleRequestRequest request = new EstimateSampleRequestRequest(
            "SR-25", 6L, 7L, LocalDate.of(2026, 10, 23), null, null, null,
            List.of(new EstimateSampleRequestRequest.Detail(1, 8L, BigDecimal.TEN,
                    BigDecimal.ZERO, "PCS", null, null)));

    @BeforeEach
    void setup() {
        var project = mock(Project.class);
        var supplier = mock(Supplier.class);
        when(entities.find(Project.class, 6L)).thenReturn(project);
        when(entities.find(Supplier.class, 7L)).thenReturn(supplier);
        when(entities.find(Product.class, 8L)).thenReturn(mock(Product.class));
        when(repository.saveAndFlush(any())).thenReturn(saved);
        when(saved.getId()).thenReturn(25L);
        when(saved.getProject()).thenReturn(project);
        when(saved.getSupplier()).thenReturn(supplier);
        when(saved.getDetails()).thenReturn(List.of());
        when(provider.getObject()).thenReturn(engine);
    }

    @Test
    void savesBeforeStartingWorkflowWithDocumentIdRatherThanProjectId() {
        assertEquals(25L, service.create(request, "test").id());
        var sequence = inOrder(repository, engine);
        sequence.verify(repository).saveAndFlush(any());
        sequence.verify(engine).startWorkflow("SAMPLE_REQUEST", 25L);
        verify(engine, never()).startWorkflow("PROJECT", 6L);
    }

    @Test
    void propagatesWorkflowFailureToTheTransactionalCaller() {
        when(engine.startWorkflow("SAMPLE_REQUEST", 25L)).thenThrow(new IllegalStateException("definition failure"));
        assertThrows(IllegalStateException.class, () -> service.create(request, "test"));
    }
}
