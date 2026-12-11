package com.erp.online.workflow.application;

import org.springframework.stereotype.Service;

import com.erp.online.shared.exception.ApiBusinessException;
import com.erp.online.workflow.application.dto.WorkflowActionRequest;
import com.erp.online.workflow.application.dto.WorkflowRuntimeResponse;
import com.erp.online.workflow.domain.WorkflowExecutionContext;
import com.erp.online.workflow.domain.WorkflowInstance;
import com.erp.online.workflow.repository.WorkflowInstanceRepository;

import jakarta.transaction.Transactional;

@Service
public class WorkflowCommandService {
    private final com.erp.online.security.PurchaseOrderAuthorization authorization;
    private final com.erp.online.security.AuthorizationService currentUser;
    private final WorkflowInstanceRepository instanceRepository;

    private final WorkflowEngine workflowEngine;

    private final WorkflowRuntimeService workflowRuntimeService;

    public WorkflowCommandService(WorkflowInstanceRepository instanceRepository, WorkflowEngine workflowEngine,
            WorkflowRuntimeService workflowRuntimeService,
            com.erp.online.security.PurchaseOrderAuthorization authorization,
            com.erp.online.security.AuthorizationService currentUser) {
        this.authorization = authorization;
        this.currentUser = currentUser;
        this.instanceRepository = instanceRepository;
        this.workflowEngine = workflowEngine;
        this.workflowRuntimeService = workflowRuntimeService;
    }

    @Transactional
    public WorkflowRuntimeResponse execute(Long workflowInstanceId, String actionCode, WorkflowActionRequest request,
            String executeBy) {
        WorkflowInstance instance = instanceRepository.findForUpdateById(workflowInstanceId)
                .orElseThrow(() -> ApiBusinessException.notFound("WorkflowInstanceが存在しません: " + workflowInstanceId));

        // 定義済み遷移の元伝票の参照と、作成先/承認操作を両方確認する。
        new com.erp.online.security.WorkflowBusinessAuthorization(currentUser,authorization)
            .requireAction(instance.getBusinessType(),instance.getBusinessId(),actionCode);
        executeBy = currentUser.currentUser().userCode();

        WorkflowExecutionContext context = new WorkflowExecutionContext(instance.getId(), instance.getBusinessType(),
                instance.getBusinessId(), executeBy, request.payload());

        workflowEngine.executeTransition(workflowInstanceId, actionCode, context);

        return workflowRuntimeService.getRuntime(instance.getBusinessType(), instance.getBusinessId());
    }
}
