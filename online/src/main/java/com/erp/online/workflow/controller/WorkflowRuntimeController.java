package com.erp.online.workflow.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.erp.online.workflow.application.WorkflowCommandService;
import com.erp.online.workflow.application.WorkflowRuntimeService;
import com.erp.online.workflow.application.dto.WorkflowActionRequest;
import com.erp.online.workflow.application.dto.WorkflowRuntimeResponse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/workflows")
@Validated
public class WorkflowRuntimeController {
    private final com.erp.online.security.WorkflowBusinessAuthorization authorization;
    private final WorkflowRuntimeService workflowRuntimeService;

    private final WorkflowCommandService workflowCommandService;
    private final com.erp.online.accounting.journal.application.DatabaseJournalWorkflow journalWorkflow;

    public WorkflowRuntimeController(WorkflowRuntimeService workflowRuntimeService,
            WorkflowCommandService workflowCommandService,
            com.erp.online.security.WorkflowBusinessAuthorization authorization,
            com.erp.online.accounting.journal.application.DatabaseJournalWorkflow journalWorkflow) {
        this.journalWorkflow=journalWorkflow;
        this.authorization = authorization;
        this.workflowRuntimeService = workflowRuntimeService;
        this.workflowCommandService = workflowCommandService;
    }

    /**
     * ワークフローのRuntimeを取得する
     * 例：GET /api/workflows/runtime?businessType=PURCHASE_ORDER&businessId=1
     */
    @GetMapping("/runtime")
    public WorkflowRuntimeResponse getRuntime(
            @RequestParam @NotBlank String businessType,

            @RequestParam @Positive Long businessId) {
        authorization.requireRead(businessType,businessId);
        if ("JOURNAL".equals(businessType)) return journalWorkflow.getRuntime(businessId);
        return workflowRuntimeService.getRuntime(businessType, businessId);
    }

    @PostMapping("/{instanceId}/actions/{actionCode}")
    public WorkflowRuntimeResponse executeAction(
            @PathVariable @Positive Long instanceId,
            @PathVariable @NotBlank String actionCode,
            @RequestBody(required = false) WorkflowActionRequest request, java.security.Principal principal) {
        WorkflowActionRequest effectiveRequest = request == null ? WorkflowActionRequest.empty() : request;
        return workflowCommandService.execute(instanceId, actionCode, effectiveRequest, principal.getName());
    }
}
