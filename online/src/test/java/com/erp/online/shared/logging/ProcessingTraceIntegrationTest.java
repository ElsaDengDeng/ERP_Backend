package com.erp.online.shared.logging;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.erp.online.workflow.application.WorkflowEngine;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessingTraceIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private WorkflowEngine workflowEngine;
    private SnapshotAppender appender;
    private Logger root;

    @BeforeEach
    void capture() {
        root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        appender = new SnapshotAppender();
        appender.start();
        root.addAppender(appender);
    }

    @AfterEach
    void release() {
        root.detachAppender(appender);
        appender.stop();
        MDC.clear();
    }

    @Test
    void correlatesApiServiceRepositoryAndActualSql() throws Exception {
        mockMvc.perform(get("/api/purchase-orders").param("size", "1")
                .header("X-Request-ID", "integration-api-001"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-ID", "integration-api-001"));

        assertStage("integration-api-001", "API", "event=api.start");
        assertStage("integration-api-001", "SERVICE", "event=process.start");
        assertStage("integration-api-001", "DB", "event=process.start");
        assertStage("integration-api-001", "API", "status=200");
        assertTrue(appender.list.stream().anyMatch(event -> event.getLoggerName().equals("org.hibernate.SQL")
                && "integration-api-001".equals(event.getMDCPropertyMap().get("requestId"))),
                "Actual SQL must share the API requestId");
        assertNull(MDC.get("requestId"));
        assertNull(MDC.get("stage"));
    }

    @Test
    void handledServiceFailureHasErrorLogAndRealHttpStatus() throws Exception {
        mockMvc.perform(get("/api/purchase-orders/9223372036854775807")
                .header("X-Request-ID", "integration-error-001"))
                .andExpect(status().isBadRequest());
        assertStage("integration-error-001", "SERVICE", "event=process.error");
        assertStage("integration-error-001", "API", "status=400");
        assertNull(MDC.get("requestId"));
    }

    @Test
    void tracesWorkflowDatabaseFailureAndRestoresOuterStage() {
        MDC.put("requestId", "integration-workflow-001");
        MDC.put("stage", "API");
        WorkflowExecutionContext context = new WorkflowExecutionContext(
                Long.MAX_VALUE, "PURCHASE_ORDER", Long.MAX_VALUE, "TEST", Map.of());
        assertThrows(IllegalArgumentException.class,
                () -> workflowEngine.executeTransition(Long.MAX_VALUE, "APPROVE", context));
        assertStage("integration-workflow-001", "WORKFLOW", "event=process.start");
        assertStage("integration-workflow-001", "WORKFLOW", "event=workflow.transition.request");
        assertStage("integration-workflow-001", "WORKFLOW", "event=process.error");
        assertStage("integration-workflow-001", "DB", "event=process.start");
        assertEquals("API", MDC.get("stage"));
    }

    private void assertStage(String requestId, String stage, String messagePart) {
        assertTrue(appender.list.stream().anyMatch(event ->
                requestId.equals(event.getMDCPropertyMap().get("requestId"))
                && stage.equals(event.getMDCPropertyMap().get("stage"))
                && event.getFormattedMessage().contains(messagePart)),
                "Missing correlated log: " + stage + " " + messagePart);
    }

    private static class SnapshotAppender extends ListAppender<ILoggingEvent> {
        @Override
        protected void append(ILoggingEvent event) {
            event.prepareForDeferredProcessing();
            super.append(event);
        }
    }
}
