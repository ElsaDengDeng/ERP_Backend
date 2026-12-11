package com.erp.online.workflow.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import com.erp.online.workflow.action.WorkflowActionHandlerRegistry;
import com.erp.online.workflow.domain.WorkflowDefinition;
import com.erp.online.workflow.domain.WorkflowDefinitionValidator;
import com.erp.online.workflow.repository.WorkflowDefinitionRepository;
import com.erp.online.workflow.repository.WorkflowMetadataWriter;
import tools.jackson.databind.ObjectMapper;

class WorkflowMetadataServiceTest {
    private final WorkflowDefinitionRepository definitions = mock(WorkflowDefinitionRepository.class);
    private final WorkflowActionHandlerRegistry handlers = mock(WorkflowActionHandlerRegistry.class);
    private final WorkflowDefinitionValidator validator = mock(WorkflowDefinitionValidator.class);
    private final RecordingWriter writer = new RecordingWriter();

    private WorkflowMetadataService service() throws Exception {
        var definition = WorkflowDefinition.create("test", "test", "test", 1, "test");
        when(definitions.findById(anyLong())).thenReturn(Optional.of(definition));
        return new WorkflowMetadataService(definitions, new WorkflowTemplateCatalog(new ObjectMapper()),
                writer, handlers, validator);
    }

    @Test
    void provisionsCompletePurchaseOrderRouteAndBothColumnAliases() throws Exception {
        when(handlers.contains(anyString())).thenReturn(true);
        service().ensureDefinition("PURCHASE_ORDER");
        assertEquals("PURCHASE_ORDER", writer.lockedType);
        assertEquals(1, writer.rows("F_WorkflowDefinition").size());
        assertEquals(3, writer.rows("F_WorkflowNode").size());
        assertEquals(2, writer.rows("F_WorkflowTransition").size());
        assertEquals(2, writer.rows("F_WorkflowAction").size());
        var transitions = writer.rows("F_WorkflowTransition");
        assertEquals(List.of("APPROVE_ORDER", "CREATE_PROCESSING_INSTRUCTION"), transitions.stream()
                .map(row -> row.get("WorkflowTransition_Code")).toList());
        for (var row : transitions) {
            assertEquals(true, row.get("WorkflowTransition_Active"));
            assertEquals(row.get("Priority"), row.get("WorkflowTransition_Priority"));
            assertNotEquals(row.get("WorkflowTransition_FromNodeId"), row.get("WorkflowTransition_ToNodeId"));
        }
        for (var row : writer.rows("F_WorkflowNode")) {
            assertEquals(row.get("WorkflowNode_Code"), row.get("WorkflowNode_NodeCode"));
            assertEquals("{\"autoAdvance\":false}", row.get("WorkflowNode_Properties"));
        }
        for (var row : writer.rows("F_WorkflowAction")) {
            assertEquals(row.get("WorkflowAction_Code"), row.get("WorkflowAction_ActionCode"));
            assertEquals("BEFORE_TRANSITION", row.get("WorkflowAction_TriggerType"));
            assertNull(row.get("WorkflowNode_ID"));
            assertTrue(row.get("WorkflowTransition_ID") instanceof Long);
        }
    }

    @Test
    void recordsNextStageButDisablesUnimplementedBusinessHandler() throws Exception {
        service().ensureDefinition("PROCESSING_INSTRUCTION");
        assertEquals(2, writer.rows("F_WorkflowNode").size());
        var transition = writer.rows("F_WorkflowTransition").getFirst();
        assertEquals("CREATE_DELIVERY_SCHEDULE", transition.get("WorkflowTransition_Code"));
        assertEquals(false, transition.get("WorkflowTransition_Active"));
        var action = writer.rows("F_WorkflowAction").getFirst();
        assertEquals("CREATE_DELIVERY_SCHEDULE_FROM_INSTRUCTION", action.get("WorkflowAction_HandlerKey"));
        assertEquals(false, action.get("WorkflowAction_Active"));
    }

    @Test
    void reusesExistingDefinitionWithoutRewritingSharedStages() throws Exception {
        var existing = WorkflowDefinition.create("custom", "custom", "PROCESSING_INSTRUCTION", 4, "custom");
        when(definitions.findFirstByBusinessTypeAndActiveTrueOrderByVersionNoDesc("PROCESSING_INSTRUCTION"))
                .thenReturn(Optional.of(existing));
        assertSame(existing, service().ensureDefinition("PROCESSING_INSTRUCTION"));
        assertTrue(writer.insertions.isEmpty());
        verify(validator).validate(existing);
    }

    @Test
    void doesNotRecreateAnIntentionallyDisabledVersion() throws Exception {
        when(definitions.findByCodeAndVersionNo("PROCESSING_INSTRUCTION_PROCESSING", 1))
                .thenReturn(Optional.of(mock(WorkflowDefinition.class)));
        assertThrows(IllegalStateException.class, () -> service().ensureDefinition("PROCESSING_INSTRUCTION"));
        assertTrue(writer.insertions.isEmpty());
    }

    @Test
    void unknownBusinessTypeDoesNotInsertPartialMetadata() {
        assertThrows(IllegalStateException.class, () -> service().ensureDefinition("UNKNOWN"));
        assertTrue(writer.insertions.isEmpty());
    }

    @Test
    void everyConfiguredDocumentHasAConnectedRouteToTheNextStage() throws Exception {
        var catalog = new WorkflowTemplateCatalog(new ObjectMapper());
        for (String type : List.of("SAMPLE_REQUEST", "PURCHASE_ORDER", "PROCESSING_INSTRUCTION",
                "DELIVERY_SCHEDULE", "PRODUCTION_REPORT")) {
            var template = catalog.require(type);
            assertFalse(template.transitions().isEmpty());
            WorkflowTemplateCatalog.validate(template);
        }
        var valid = catalog.require("PROCESSING_INSTRUCTION");
        assertThrows(IllegalArgumentException.class, () -> WorkflowTemplateCatalog.validate(
                new WorkflowTemplateCatalog.Template(valid.businessType(), valid.workflowCode(), valid.name(),
                        valid.version(), valid.nodes(), List.of())));
    }

    private static class RecordingWriter extends WorkflowMetadataWriter {
        private record Insertion(String table, Map<String, Object> values) { }
        private final List<Insertion> insertions = new ArrayList<>();
        private String lockedType;
        RecordingWriter() { super(mock(JdbcTemplate.class)); }
        @Override public void lockBusinessType(String type) { lockedType = type; }
        @Override public Map<String, String> columns(String table) {
            var columns = new LinkedHashMap<String, String>();
            for (String alias : List.of("WorkflowDefinition_Description", "LayoutDefinition_Description",
                    "WorkflowNode_Code", "WorkflowNode_NodeCode", "WorkflowNode_Name", "WorkflowNode_NodeName",
                    "WorkflowNode_Type", "WorkflowNode_NodeType", "Priority", "WorkflowTransition_Priority",
                    "WorkflowAction_Code", "WorkflowAction_ActionCode", "WorkflowAction_Type", "WorkflowAction_ActionType")) {
                columns.put(alias.toLowerCase(Locale.ROOT), alias);
            }
            return columns;
        }
        @Override public long insert(String table, String id, Map<String, Object> values) {
            insertions.add(new Insertion(table, new LinkedHashMap<>(values)));
            return insertions.size();
        }
        List<Map<String, Object>> rows(String table) {
            return insertions.stream().filter(row -> row.table().equals(table)).map(Insertion::values).toList();
        }
    }
}
