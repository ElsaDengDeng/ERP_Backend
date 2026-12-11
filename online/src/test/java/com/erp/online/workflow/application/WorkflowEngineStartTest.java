package com.erp.online.workflow.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import com.erp.online.workflow.action.WorkflowActionHandlerRegistry;
import com.erp.online.workflow.domain.*;
import com.erp.online.workflow.repository.*;

class WorkflowEngineStartTest {
    private final WorkflowMetadataService metadata = mock(WorkflowMetadataService.class);
    private final WorkflowInstanceRepository instances = mock(WorkflowInstanceRepository.class);
    private final WorkflowNodeRepository nodes = mock(WorkflowNodeRepository.class);
    private final WorkflowEngine engine = new WorkflowEngine(mock(WorkflowDefinitionRepository.class), nodes,
            mock(WorkflowHistoryRepository.class), instances, mock(WorkflowTransitionRepository.class),
            mock(WorkflowActionRepository.class), mock(WorkflowConditionEvaluator.class),
            mock(WorkflowActionHandlerRegistry.class), mock(WorkflowNodePropertiesReader.class), metadata);

    @Test
    void provisionsNextDocumentDefinitionBeforeStartingItsInstance() {
        var definition = mock(WorkflowDefinition.class);
        when(definition.getId()).thenReturn(10L);
        when(metadata.ensureDefinition("PROCESSING_INSTRUCTION")).thenReturn(definition);
        var initial = mock(WorkflowNode.class);
        when(initial.isInitialNode()).thenReturn(true);
        when(nodes.findByWorkflowDefinition_IdAndInitialNodeTrue(10L)).thenReturn(List.of(initial));
        when(instances.save(any())).thenAnswer(call -> call.getArgument(0));
        var instance = engine.startWorkflow("PROCESSING_INSTRUCTION", 42L);
        assertEquals(42L, instance.getBusinessId());
        assertEquals("PROCESSING_INSTRUCTION", instance.getBusinessType());
        assertEquals("RUNNING", instance.getInstanceStatus());
        assertSame(initial, instance.getCurrentNode());
        var order = inOrder(metadata, instances);
        order.verify(metadata).ensureDefinition("PROCESSING_INSTRUCTION");
        order.verify(instances).findByBusinessTypeAndBusinessId("PROCESSING_INSTRUCTION", 42L);
        order.verify(instances).save(any());
    }

    @Test
    void duplicateDocumentDoesNotCreateAnotherInstance() {
        when(instances.findByBusinessTypeAndBusinessId("PURCHASE_ORDER", 9L))
                .thenReturn(Optional.of(mock(WorkflowInstance.class)));
        assertThrows(IllegalArgumentException.class, () -> engine.startWorkflow("PURCHASE_ORDER", 9L));
        verify(instances, never()).save(any());
    }

    @Test
    void provisioningFailureDoesNotRegisterAnInstance() {
        when(metadata.ensureDefinition(anyString())).thenThrow(new IllegalStateException("invalid metadata"));
        assertThrows(IllegalStateException.class, () -> engine.startWorkflow("PROCESSING_INSTRUCTION", 42L));
        verifyNoInteractions(instances);
    }
}
