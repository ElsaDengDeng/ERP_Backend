package com.erp.online.workflow.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.erp.online.workflow.domain.*;
import com.erp.online.workflow.repository.*;

class WorkflowRuntimeServiceTest {
    private final WorkflowInstanceRepository instances = mock(WorkflowInstanceRepository.class);
    private final WorkflowTransitionRepository transitions = mock(WorkflowTransitionRepository.class);
    private final WorkflowRuntimeService service = new WorkflowRuntimeService(instances, transitions);
    private final WorkflowInstance instance = mock(WorkflowInstance.class);
    private final WorkflowNode node = mock(WorkflowNode.class);

    @BeforeEach
    void setup() {
        var definition = mock(WorkflowDefinition.class);
        when(definition.getId()).thenReturn(10L);
        when(definition.getWorkflowCode()).thenReturn("SAMPLE_REQUEST_PROCESSING");
        when(definition.getVersionNo()).thenReturn(1);
        when(instance.getId()).thenReturn(14L);
        when(instance.getWorkflowDefinition()).thenReturn(definition);
        when(instance.getCurrentNode()).thenReturn(node);
        when(instance.getBusinessType()).thenReturn("SAMPLE_REQUEST");
        when(instance.getBusinessId()).thenReturn(25L);
        when(instance.getInstanceStatus()).thenReturn("RUNNING");
        when(node.getId()).thenReturn(60L);
        when(node.getNodeCode()).thenReturn("REQUEST_CREATED");
        when(instances.findRuntimeByBusinessTypeAndBusinessId("SAMPLE_REQUEST", 25L))
                .thenReturn(Optional.of(instance));
    }

    @Test
    void returnsTheDocumentPurchaseOrderTransition() {
        var transition = mock(WorkflowTransition.class);
        when(transition.getTransitionCode()).thenReturn("CREATE_PURCHASE_ORDER");
        when(transitions.findByWorkflowDefinition_IdAndFromNode_IdAndActiveTrueOrderByPriorityAsc(10L, 60L))
                .thenReturn(List.of(transition));
        var result = service.getRuntime("SAMPLE_REQUEST", 25L);
        assertEquals("SAMPLE_REQUEST_PROCESSING", result.workflowCode());
        assertEquals("REQUEST_CREATED", result.currentNode().code());
        assertEquals("CREATE_PURCHASE_ORDER", result.availableTransitions().getFirst().code());
    }

    @ParameterizedTest
    @ValueSource(strings = {"COMPLETED", "CANCELLED"})
    void inactiveInstancesHaveNoAvailableTransitions(String status) {
        when(instance.getInstanceStatus()).thenReturn(status);
        assertTrue(service.getRuntime("SAMPLE_REQUEST", 25L).availableTransitions().isEmpty());
        verifyNoInteractions(transitions);
    }

    @Test
    void terminalNodesHaveNoAvailableTransitions() {
        when(node.isTerminalNode()).thenReturn(true);
        assertTrue(service.getRuntime("SAMPLE_REQUEST", 25L).availableTransitions().isEmpty());
        verifyNoInteractions(transitions);
    }
}
