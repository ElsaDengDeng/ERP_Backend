package com.erp.online.accounting.journal;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import com.erp.online.security.ErpPrincipal;
import com.erp.online.accounting.journal.application.JournalService;
import com.erp.online.accounting.journal.controller.JournalOptionsController;

/** 明示指定時のみローカルSQL Serverの既存データを読み取る。認証情報・会計データを変更しない。 */
@EnabledIfSystemProperty(named="erp.journal.database-test", matches="true")
@SpringBootTest(properties={"erp.security.bootstrap-sample-credentials=false", "accounting.journal.worker.enabled=false"})
@Transactional(readOnly=true)
class JournalReadDatabaseTest {
    @Autowired JournalService journals;
    @Autowired JournalOptionsController options;
    @Autowired JdbcTemplate jdbc;
    @AfterEach void clearUser() { SecurityContextHolder.clearContext(); }
    @Test void readsListDetailsAndMasterOptionsUsingRealDatabase() {
        var id=jdbc.queryForObject("SELECT AppUser_ID FROM dbo.M_AppUser WHERE UserCode='DEMO_ADMIN'",Long.class);
        var principal=new ErpPrincipal(id,"DEMO_ADMIN","接続検証", "unused");
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal,null,java.util.List.of()));
        var page=journals.findAll(0,20,"DEMO_ADMIN");
        assertNotNull(page.content());
        var date=java.time.LocalDate.now();
        if (!page.content().isEmpty()) {
            var summary=page.content().getFirst();
            var detail=journals.findById(summary.id(),"DEMO_ADMIN");
            assertEquals(summary.journalNo(),detail.journalNo());
            assertTrue(detail.version().matches("[a-fA-F0-9]{16}"));
            date=detail.documentDate();
        }
        var result=options.get(date);
        assertNotNull(result.accounts()); assertNotNull(result.fiscalPeriods());
        assertNotNull(result.subAccounts()); assertNotNull(result.taxCodes());
    }
}
