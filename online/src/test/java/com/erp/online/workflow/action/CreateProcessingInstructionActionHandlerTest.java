package com.erp.online.workflow.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.erp.online.processinginstruction.application.ProcessingInstructionService;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import tools.jackson.databind.ObjectMapper;

class CreateProcessingInstructionActionHandlerTest {

    private final ProcessingInstructionService service =
            mock(ProcessingInstructionService.class);

    private final ObjectMapper objectMapper = mock(ObjectMapper.class);

    @Test
    void processingInstructionRequestがない場合は処理しない() {
        var handler = new CreateProcessingInstructionActionHandler(
                service,
                objectMapper,
                Validation.buildDefaultValidatorFactory().getValidator());
        var context = context(Map.of());

        var exception = assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(null, context));

        assertEquals("processingInstructionRequestが必要です。",
                exception.getMessage());
        verify(service, never()).create(any(), any());
    }

    @Test
    void 不正な加工指示はBeanValidationで拒否する() {
        var handler = new CreateProcessingInstructionActionHandler(
                service,
                objectMapper,
                Validation.buildDefaultValidatorFactory().getValidator());
        var invalidRequest = new ProcessingInstructionRequest(
                "",
                1L,
                null,
                LocalDate.of(2026, 9, 29),
                null,
                null,
                null,
                List.of());
        var context = context(Map.of(
                "processingInstructionRequest",
                invalidRequest));
        when(objectMapper.convertValue(
                invalidRequest,
                ProcessingInstructionRequest.class))
                .thenReturn(invalidRequest);

        assertThrows(
                ConstraintViolationException.class,
                () -> handler.execute(null, context));
        verify(service, never()).create(any(), any());
    }

    @Test
    void 正常な加工指示をWorkflow対象の発注に登録する() {
        var handler = new CreateProcessingInstructionActionHandler(
                service,
                objectMapper,
                Validation.buildDefaultValidatorFactory().getValidator());
        var request = new ProcessingInstructionRequest(
                "PI-0001",
                1L,
                2L,
                LocalDate.of(2026, 9, 29),
                null,
                null,
                null,
                List.of(new ProcessingInstructionRequest.Detail(
                        1,
                        100L,
                        "CUT",
                        BigDecimal.ONE,
                        "PCS",
                        null)));
        var context = context(Map.of(
                "processingInstructionRequest",
                request));
        when(objectMapper.convertValue(
                request,
                ProcessingInstructionRequest.class))
                .thenReturn(request);

        handler.execute(null, context);

        verify(service).create(request, "tester");
    }

    private WorkflowExecutionContext context(Map<String, Object> payload) {
        return new WorkflowExecutionContext(
                10L,
                "PURCHASE_ORDER",
                1L,
                "tester",
                payload);
    }
}
