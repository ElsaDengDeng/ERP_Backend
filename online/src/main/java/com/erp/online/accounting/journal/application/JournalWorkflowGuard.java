package com.erp.online.accounting.journal.application;

import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import com.erp.online.workflow.action.WorkflowActionHandler;
import com.erp.online.workflow.domain.*;
import static com.erp.online.accounting.journal.domain.RuleViolation.require;

/** 共通エンジンから業務コマンドを再帰実行せず、保存済みの仕訳状態を確認する。 */
@Component
public class JournalWorkflowGuard implements WorkflowActionHandler {
    private final JdbcTemplate jdbc;
    public JournalWorkflowGuard(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public String handlerKey() { return "JOURNAL_APPROVAL_SYNC"; }
    public void execute(WorkflowAction action,WorkflowExecutionContext context) {
        require("JOURNAL".equals(context.businessType()) && context.get("financialRevision") instanceof Number,
            "WORKFLOW_COMMAND","仕訳専用APIから実行してください。");
        var expected=switch(String.valueOf(context.get("journalAction"))) {
            case "SUBMIT" -> "SUBMITTED";
            case "APPROVE","POST" -> "APPROVED";
            case "REJECT" -> "REJECTED";
            case "WITHDRAW","EDIT" -> "NOT_SUBMITTED";
            default -> throw new IllegalArgumentException("未対応の仕訳操作です。");
        };
        var row=jdbc.queryForMap("SELECT FinancialRevision,ApprovalStatus,Status FROM dbo.T_Journal WHERE Journal_ID=?",context.businessId());
        require(expected.equals(row.get("ApprovalStatus"))
            && ((Number)row.get("FinancialRevision")).longValue()==((Number)context.get("financialRevision")).longValue()
            && ("POST".equals(context.get("journalAction"))?"POSTED":"DRAFT").equals(row.get("Status")),
            "WORKFLOW_STATE","仕訳の保存状態とWorkflow操作が一致しません。");
    }
}
