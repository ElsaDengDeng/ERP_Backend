package com.erp.online.accounting.journal.application;

import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.erp.online.accounting.journal.application.dto.JournalModels;
import com.erp.online.accounting.journal.application.dto.JournalModels.View;
import com.erp.online.accounting.journal.repository.JournalRepository;
import com.erp.online.security.AuthorizationService;
import com.erp.online.workflow.application.*;
import com.erp.online.workflow.application.dto.WorkflowRuntimeResponse;
import com.erp.online.workflow.domain.WorkflowExecutionContext;
import com.erp.online.workflow.repository.WorkflowInstanceRepository;
import static com.erp.online.accounting.journal.domain.RuleViolation.require;

/** 仕訳と共通Workflowを同一トランザクションで進め、承認対象の版を監査記録で照合する。 */
@Component
@Primary
public class DatabaseJournalWorkflow implements JournalApprovalWorkflow {
    private final WorkflowEngine engine;
    private final WorkflowInstanceRepository instances;
    private final WorkflowRuntimeService runtime;
    private final JournalRepository journals;
    private final AuthorizationService authorization;
    private final JournalAccess access;
    private final JdbcTemplate jdbc;
    private final EntityManager em;

    public DatabaseJournalWorkflow(WorkflowEngine engine, WorkflowInstanceRepository instances,
            WorkflowRuntimeService runtime, JournalRepository journals, AuthorizationService authorization,
            JournalAccess access, JdbcTemplate jdbc, EntityManager em) {
        this.engine = engine;
        this.instances = instances;
        this.runtime = runtime;
        this.journals = journals;
        this.authorization = authorization;
        this.access = access;
        this.jdbc = jdbc;
        this.em = em;
    }

    private String stage(View view) {
        if ("POSTED".equals(view.accountingStatus()))
            return "POSTED";
        return switch (view.approvalStatus()) {
        case "SUBMITTED" -> "SUBMITTED";
        case "APPROVED" -> "APPROVED";
        default -> "DRAFT";
        };
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void transition(String action, View before, View after, String actor, UUID trace) {
        em.flush();
        var existing = instances.findByBusinessTypeAndBusinessId("JOURNAL", after.id());
        if (existing.isEmpty()) {
            // 旧伝票の承認を推測して作らない。編集または取下げで解除し、改めて申請する。
            boolean reset = "EDIT".equals(action) || "WITHDRAW".equals(action);
            require("CREATE".equals(action) || reset || ("SUBMIT".equals(action) && "DRAFT".equals(stage(before))),
                    "WORKFLOW_HISTORY_REQUIRED", "旧仕訳は編集または取下げ後に再申請してください。");
            engine.startWorkflow("JOURNAL", after.id());
            if (!"SUBMIT".equals(action))
                return;
        } else {
            var instance = instances.findForUpdateById(existing.get().getId()).orElseThrow();
            require(before != null && instance.getCurrentNode().getNodeCode().equals(stage(before)), "WORKFLOW_STATE",
                    "仕訳とWorkflowの状態が一致しません。再読み込みしてください。");
            if ("EDIT".equals(action) && "DRAFT".equals(stage(before)))
                return;
        }
        if ("APPROVE".equals(action))
            verifyEvidence(before, "SUBMIT", before.submittedBy());
        var context = new WorkflowExecutionContext(null, "JOURNAL", after.id(), actor, Map.of("journalAction", action,
                "financialRevision", after.financialRevision(), "traceId", trace.toString()));
        engine.executeBusinessTransition("JOURNAL", after.id(), action, context);
        em.flush();
    }

    private void verifyEvidence(View journal, String action, String actor) {
        em.flush();
        var rows = jdbc.queryForList("""
                SELECT TOP(1) ActionCode,ExecutedBy,
                  TRY_CONVERT(bigint,JSON_VALUE(ChangeData,'$.after.financialRevision')) AS Revision,
                  JSON_VALUE(ChangeData,'$.after.approvalStatus') AS ApprovalStatus
                FROM dbo.E_AccountingAuditLog WITH(UPDLOCK,HOLDLOCK)
                WHERE TargetType='JOURNAL' AND TargetID=?
                  AND ActionCode IN ('SUBMIT','APPROVE','EDIT','WITHDRAW','REJECT')
                ORDER BY AccountingAuditLog_ID DESC
                """, journal.id());
        boolean valid = !rows.isEmpty() && action.equals(rows.getFirst().get("ActionCode")) && actor != null
                && actor.equalsIgnoreCase(String.valueOf(rows.getFirst().get("ExecutedBy")))
                && rows.getFirst().get("Revision") instanceof Number revision
                && revision.longValue() == journal.financialRevision()
                && ("APPROVE".equals(action) ? "APPROVED" : "SUBMITTED").equals(rows.getFirst().get("ApprovalStatus"));
        require(valid, "APPROVAL_EVIDENCE", "現在の仕訳版に対する申請・承認証跡がありません。再申請してください。");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void verifyApproved(View journal) {
        var instance = instances.findByBusinessTypeAndBusinessId("JOURNAL", journal.id())
                .orElseThrow(() -> new com.erp.online.accounting.journal.domain.RuleViolation("APPROVAL_EVIDENCE",
                        "承認Workflowがありません。再申請してください。"));
        var locked = instances.findForUpdateById(instance.getId()).orElseThrow();
        require("APPROVED".equals(locked.getCurrentNode().getNodeCode())
                && "RUNNING".equals(locked.getInstanceStatus()), "APPROVAL_EVIDENCE", "Workflowが承認済みではありません。");
        require(journal.approvedRevision() != null && journal.approvedRevision() == journal.financialRevision(),
                "STALE_APPROVAL", "現在の仕訳版に対する承認が必要です。");
        verifyEvidence(journal, "APPROVE", journal.approvedBy());
    }

    @Transactional(readOnly = true)
    public WorkflowRuntimeResponse getRuntime(long id) {
        authorization.requireLegacy("journal", "read");
        var actor = authorization.currentUser().userCode();
        var entity = journals.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "仕訳がありません。"));
        var view = entity.view();
        WorkflowRuntimeResponse result;
        if (instances.findByBusinessTypeAndBusinessId("JOURNAL", id).isPresent())
            result = runtime.getRuntime("JOURNAL", id);
        else {
            boolean editable = "DRAFT".equals(stage(view));
            var edges = editable ? List.of(new WorkflowRuntimeResponse.Transition(0L, "SUBMIT", "申請"))
                    : "SUBMITTED".equals(stage(view))
                            ? List.of(new WorkflowRuntimeResponse.Transition(0L, "WITHDRAW", "取下げ"))
                            : List.<WorkflowRuntimeResponse.Transition>of();
            result = new WorkflowRuntimeResponse(0L, "JOURNAL_APPROVAL", 1, "JOURNAL", id,
                    "POSTED".equals(stage(view)) ? "COMPLETED" : "RUNNING",
                    new WorkflowRuntimeResponse.Node(0L, editable ? "DRAFT" : "LEGACY", "既存仕訳", false), edges);
        }
        var edges = result.availableTransitions().stream().filter(edge -> {
            var op = switch (edge.code()) {
            case "SUBMIT" -> JournalAccess.Operation.SUBMIT;
            case "APPROVE" -> JournalAccess.Operation.APPROVE;
            case "REJECT" -> JournalAccess.Operation.REJECT;
            case "WITHDRAW" -> JournalAccess.Operation.WITHDRAW;
            default -> null; // EDIT/POSTは専用画面の版付きAPIで実行する。
            };
            if (op == null || !access.allowed(actor, op, view) || !"MANUAL".equals(view.sourceType()))
                return false;
            if (op == JournalAccess.Operation.APPROVE && entity.isSelfApproval(actor)
                    && !access.allowed(actor, JournalAccess.Operation.SELF_APPROVE, view))
                return false;
            return op != JournalAccess.Operation.WITHDRAW || actor.equals(view.submittedBy());
        }).toList();

        var allowedOperations = resolveAllowedOperations(actor, view);

        return new WorkflowRuntimeResponse(result.workflowInstanceId(), result.workflowCode(), result.workflowVersion(),
                result.businessType(), result.businessId(), result.instanceStatus(), result.currentNode(), edges,
                allowedOperations);
    }

    private List<String> resolveAllowedOperations(String actor, View journal) {
        return Arrays.stream(JournalAccess.Operation.values())
                .filter(operation -> operation != JournalAccess.Operation.SELF_APPROVE)
                .filter(operation -> access.allowed(actor, operation, journal))
                .map(operation -> operation.name().toLowerCase(Locale.ROOT)).toList();
    }
}
