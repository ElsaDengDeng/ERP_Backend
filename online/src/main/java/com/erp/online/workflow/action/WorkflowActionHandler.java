package com.erp.online.workflow.action;

import com.erp.online.workflow.domain.WorkflowAction;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

public interface WorkflowActionHandler {

    String  handlerKey();

    void execute(WorkflowAction action, WorkflowExecutionContext context);

}
