package com.erp.online.accounting.journal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import com.erp.online.accounting.journal.application.*;
import com.erp.online.accounting.journal.application.dto.JournalModels.*;
import com.erp.online.accounting.journal.controller.*;
import com.erp.online.security.*;
import com.erp.online.shared.controller.ApiExceptionHandler;
import com.erp.online.workflow.controller.WorkflowRuntimeController;
import com.erp.online.workflow.application.*;

/** SQL Serverの本物の制約・トリガーを使う。すべてロールバックし、会計データを残さない。
 * Workerの処理本体は同じ検証トランザクション内で実行する（別Tx境界の検証は含まない）。 */
@EnabledIfSystemProperty(named="erp.journal.flow-test",matches="true")
@SpringBootTest(properties={"erp.security.bootstrap-sample-credentials=false","accounting.journal.worker.enabled=false",
    "spring.jpa.hibernate.ddl-auto=none"})
@Transactional
class JournalFlowDatabaseTest {
    @Autowired JournalService service;
    @Autowired JournalPostingWorker worker;
    @Autowired JournalPostingTransactions transactions;
    @Autowired DatabaseJournalWorkflow workflow;
    @Autowired WorkflowRuntimeService runtime;
    @Autowired WorkflowCommandService commands;
    @Autowired WorkflowBusinessAuthorization businessAuthorization;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper mapper;
    MockMvc mvc;
    String actor;
    String maker,approver;
    long period,account;
    LocalDate date;
    @BeforeEach void setup() {
        mvc=MockMvcBuilders.standaloneSetup(new JournalController(service,worker),
            new WorkflowRuntimeController(runtime,commands,businessAuthorization,workflow))
            .setControllerAdvice(new ApiExceptionHandler(),new JournalExceptionHandler()).build();
        var p=jdbc.queryForMap("""
            SELECT TOP(1) p.FiscalPeriod_ID,p.StartDate FROM dbo.M_FiscalPeriod p
            JOIN dbo.M_FiscalYear y ON y.FiscalYear_ID=p.FiscalYear_ID
            WHERE p.Status='OPEN' AND y.Status='OPEN' ORDER BY p.StartDate DESC
            """);
        period=((Number)p.get("FiscalPeriod_ID")).longValue(); date=((java.sql.Date)p.get("StartDate")).toLocalDate();
        account=jdbc.queryForObject("SELECT TOP(1) Account_ID FROM dbo.M_Account WHERE Active=1 AND DirectPostingAllowed=1 AND ReconciliationType='NONE' ORDER BY Account_ID",Long.class);
        String suffix=UUID.randomUUID().toString().substring(0,8).toUpperCase(java.util.Locale.ROOT);
        maker="JFLOW_M_"+suffix; approver="JFLOW_A_"+suffix;
        long role=jdbc.queryForObject("INSERT dbo.M_Role(Code,Name,CreatedBy,UpdatedBy) OUTPUT inserted.Role_ID VALUES(?,N'仕訳検証','JOURNAL_TEST','JOURNAL_TEST')",Long.class,"JFLOW_"+suffix);
        jdbc.update("""
            INSERT dbo.R_RolePermission(Role_ID,Permission_ID,CreatedBy,UpdatedBy)
            SELECT ?,Permission_ID,'JOURNAL_TEST','JOURNAL_TEST' FROM dbo.M_Permission
            WHERE Active=1 AND ScopeKind='DATA' AND (ResourceCode='journal' OR (ResourceCode='legacy_data' AND ActionCode='access'))
            """,role);
        long scope=jdbc.queryForObject("SELECT TOP(1) DataScope_ID FROM dbo.M_DataScope WHERE Active=1 AND ScopeType='ALL_COMPANIES'",Long.class);
        for(String code:List.of(maker,approver)) {
            long user=jdbc.queryForObject("INSERT dbo.M_AppUser(UserCode,DisplayName,CreatedBy,UpdatedBy) OUTPUT inserted.AppUser_ID VALUES(?,N'仕訳検証','JOURNAL_TEST','JOURNAL_TEST')",Long.class,code);
            jdbc.update("INSERT dbo.R_UserRoleAssignment(AppUser_ID,Role_ID,DataScope_ID,ValidFrom,CreatedBy,UpdatedBy) VALUES(?,?,?,DATEADD(minute,-1,SYSDATETIMEOFFSET()),'JOURNAL_TEST','JOURNAL_TEST')",user,role,scope);
        }
        as(maker);
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    void as(String code) {
        actor=code;
        long user=jdbc.queryForObject("SELECT AppUser_ID FROM dbo.M_AppUser WHERE UserCode=?",Long.class,code);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            new ErpPrincipal(user,code,code,"unused"),null,List.of()));
    }
    Draft draft() {
        return new Draft("FLOW_"+UUID.randomUUID().toString().substring(0,20),period,date,date,"仕訳一連検証",
            List.of(new LineInput(1,account,null,"借方",new BigDecimal("100"),BigDecimal.ZERO,null,null,null,null,null),
                new LineInput(2,account,null,"貸方",BigDecimal.ZERO,new BigDecimal("100"),null,null,null,null,null)));
    }
    Action action(View view) { return new Action(view.version(),"一連処理検証",UUID.randomUUID()); }
    View create() throws Exception { return command("",draft(),201); }
    View command(String path,Object body,int status) throws Exception {
        var result=mvc.perform(post("/api/accounting/journals"+path).principal(()->actor)
            .contentType("application/json").content(mapper.writeValueAsString(body)))
            .andReturn();
        var failure=result.getResolvedException();
        Throwable root=failure;
        while(root!=null && root.getCause()!=null) root=root.getCause();
        assertEquals(status,result.getResponse().getStatus(),root==null?result.getResponse().getContentAsString():root.toString());
        return mapper.readValue(result.getResponse().getContentAsString(),View.class);
    }
    View operation(View view,String operation) throws Exception { return command("/"+view.id()+"/"+operation,action(view),200); }
    View postAndProcess(View approved) throws Exception {
        UUID key=UUID.randomUUID();
        var response=mvc.perform(post("/api/accounting/journals/"+approved.id()+"/post").principal(()->actor)
            .contentType("application/json").content(mapper.writeValueAsString(new PostRequest(approved.version(),key,UUID.randomUUID()))))
            .andExpect(status().isAccepted()).andReturn();
        var event=mapper.readValue(response.getResponse().getContentAsString(),EventView.class);
        assertEquals("PENDING",event.status());
        // REQUIRES_NEWでは未コミットのテストデータが見えないため、本体を同じTxで呼び、最後に全件ロールバック。
        JournalPostingTransactions target=AopTestUtils.getTargetObject(transactions);
        assertEquals("SUCCEEDED",target.post(target.inspect(event.id())).status());
        assertEquals("SUCCEEDED",target.post(target.inspect(event.id())).status()); // 二重処理でも結果は同じ
        assertEquals(event.id(),service.requestPosting(approved.id(),new PostRequest(approved.version(),key,UUID.randomUUID()),actor).id());
        mvc.perform(get("/api/accounting/journals/events/"+event.id()).principal(()->actor))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCEEDED"));
        var posted=service.findById(approved.id(),actor);
        assertEquals("POSTED",posted.accountingStatus());
        assertEquals("COMPLETED",workflow.getRuntime(posted.id()).instanceStatus());
        return posted;
    }
    @Test void ordinaryAndReversalFlowThroughHttpAndSqlConstraints() throws Exception {
        var created=create();
        mvc.perform(get("/api/workflows/runtime").param("businessType","JOURNAL").param("businessId",created.id().toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.availableTransitions[0].code").value("SUBMIT"));
        var submitted=operation(created,"submit");
        as(approver); var approved=operation(submitted,"approve");
        assertEquals(approved.financialRevision(),approved.approvedRevision());
        var original=postAndProcess(approved);
        as(maker);
        var reversal=command("/"+original.id()+"/reverse",new Reverse(original.version(),period,date,"逆仕訳検証",UUID.randomUUID()),201);
        assertEquals(original.id(),reversal.originalJournalId());
        assertEquals(original.lines().getFirst().debit(),reversal.lines().getFirst().credit());
        assertEquals(original.lines().getFirst().credit(),reversal.lines().getFirst().debit());
        reversal=operation(reversal,"submit"); as(approver); reversal=operation(reversal,"approve");
        var postedReversal=postAndProcess(reversal);
        assertEquals(original.debitTotal(),postedReversal.creditTotal());
    }
    @Test void administratorCanSelfApproveWithExplicitAudit() throws Exception {
        as("DEMO_ADMIN"); var view=operation(create(),"submit"); view=operation(view,"approve");
        String flag=jdbc.queryForObject("SELECT TOP(1) JSON_VALUE(ChangeData,'$.metadata.administratorSelfApproval') FROM dbo.E_AccountingAuditLog WHERE TargetType='JOURNAL' AND TargetID=? AND ActionCode='APPROVE' ORDER BY AccountingAuditLog_ID DESC",String.class,view.id());
        assertEquals("true",flag); postAndProcess(view);
    }
    @Test void ordinarySelfApprovalAndMissingPermissionsAreDenied() throws Exception {
        var view=operation(create(),"submit");
        assertTrue(workflow.getRuntime(view.id()).availableTransitions().stream().noneMatch(edge->edge.code().equals("APPROVE")));
        mvc.perform(post("/api/accounting/journals/"+view.id()+"/approve").principal(()->actor)
            .contentType("application/json").content(mapper.writeValueAsString(action(view))))
            .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("SELF_APPROVAL"));
        as("DEMO_USER");
        mvc.perform(post("/api/accounting/journals/"+view.id()+"/approve").principal(()->actor)
            .contentType("application/json").content(mapper.writeValueAsString(action(view))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/workflows/runtime").param("businessType","JOURNAL").param("businessId",view.id().toString()))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/accounting/journals/"+view.id()+"/post").principal(()->actor)
            .contentType("application/json").content(mapper.writeValueAsString(new PostRequest(view.version(),UUID.randomUUID(),UUID.randomUUID()))))
            .andExpect(status().isForbidden());
    }
    @Test void approvalIsInvalidatedByEditAndOldVersionCannotSubmit() throws Exception {
        var initial=create(); var view=operation(initial,"submit"); as(approver); view=operation(view,"approve");
        var edited=service.updateDraft(view.id(),new Update(view.version(),draft(),"編集検証",UUID.randomUUID()),actor);
        assertEquals("NOT_SUBMITTED",edited.approvalStatus()); assertNull(edited.approvedRevision());
        assertEquals("DRAFT",workflow.getRuntime(view.id()).currentNode().code());
        mvc.perform(post("/api/accounting/journals/"+view.id()+"/submit").principal(()->actor)
            .contentType("application/json").content(mapper.writeValueAsString(action(initial))))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STALE_VERSION"));
    }
    @Test void workerRechecksRevokedPermissionsAndGenericWorkflowCannotBypassJournalApi() throws Exception {
        var view=operation(create(),"submit"); as(approver); view=operation(view,"approve");
        long instance=workflow.getRuntime(view.id()).workflowInstanceId();
        mvc.perform(post("/api/workflows/"+instance+"/actions/POST").principal(()->actor)
            .contentType("application/json").content("{}"))
            .andExpect(status().isForbidden());
        var event=service.requestPosting(view.id(),new PostRequest(view.version(),UUID.randomUUID(),UUID.randomUUID()),actor);
        jdbc.update("""
            UPDATE rp SET Active=0 FROM dbo.R_RolePermission rp
            JOIN dbo.M_Permission p ON p.Permission_ID=rp.Permission_ID
            JOIN dbo.R_UserRoleAssignment a ON a.Role_ID=rp.Role_ID
            JOIN dbo.M_AppUser u ON u.AppUser_ID=a.AppUser_ID
            WHERE u.UserCode=? AND p.ResourceCode='journal' AND p.ActionCode='post'
            """,actor);
        JournalPostingTransactions target=AopTestUtils.getTargetObject(transactions);
        var error=assertThrows(com.erp.online.accounting.journal.domain.RuleViolation.class,
            ()->target.post(target.inspect(event.id())));
        assertEquals("POST_ACCESS_REVOKED",error.code());
        assertEquals("DRAFT",service.findById(view.id(),actor).accountingStatus());
    }
}
