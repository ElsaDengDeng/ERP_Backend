package com.erp.online.accounting.journal.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import com.erp.online.security.AuthorizationService;

/** 既存仕訳入力画面用の候補。口座番号や認証情報は返さない。 */
@RestController
@RequestMapping("/api/accounting/journals")
public class JournalOptionsController {
    private final JdbcTemplate jdbc;
    private final AuthorizationService authorization;
    public JournalOptionsController(JdbcTemplate jdbc,AuthorizationService authorization) { this.jdbc=jdbc; this.authorization=authorization; }
    public record Option(long id,String code,String name,boolean selectable,Long accountId,String rate) {}
    public record Options(List<Option> fiscalPeriods,List<Option> accounts,List<Option> subAccounts,List<Option> taxCodes,
            List<Option> customers,List<Option> suppliers,List<Option> bankAccounts) {}
    private List<Option> options(String sql,Object... parameters) {
        return jdbc.query(sql,(rs,n)->new Option(rs.getLong("id"),rs.getString("code"),rs.getString("name"),
            rs.getBoolean("selectable"),rs.getObject("accountId",Long.class),rs.getString("rate")),parameters);
    }
    @GetMapping("/options") @Transactional(readOnly=true)
    public Options get(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate documentDate) {
        authorization.requireLegacy("journal","read");
        return new Options(
            options("""
                SELECT p.FiscalPeriod_ID AS id,CONCAT(y.Code,'-',p.PeriodNo) AS code,p.Name AS name,
                  CASE WHEN p.Status='OPEN' AND y.Status='OPEN' THEN 1 ELSE 0 END AS selectable,
                  CAST(NULL AS BIGINT) AS accountId,CAST(NULL AS VARCHAR(30)) AS rate
                FROM dbo.M_FiscalPeriod p JOIN dbo.M_FiscalYear y ON y.FiscalYear_ID=p.FiscalYear_ID ORDER BY p.StartDate
                """),
            options("""
                SELECT Account_ID AS id,Code AS code,Name AS name,
                  CASE WHEN Active=1 AND DirectPostingAllowed=1 THEN 1 ELSE 0 END AS selectable,
                  CAST(NULL AS BIGINT) AS accountId,CAST(NULL AS VARCHAR(30)) AS rate FROM dbo.M_Account ORDER BY Code
                """),
            options("""
                SELECT s.SubAccount_ID AS id,s.Code AS code,s.Name AS name,
                  CASE WHEN s.Active=1 AND a.Active=1 THEN 1 ELSE 0 END AS selectable,
                  s.Account_ID AS accountId,CAST(NULL AS VARCHAR(30)) AS rate
                FROM dbo.M_SubAccount s JOIN dbo.M_Account a ON a.Account_ID=s.Account_ID ORDER BY s.Account_ID,s.Code
                """),
            options("""
                SELECT TaxCode_ID AS id,Code AS code,Name AS name,
                  CASE WHEN ValidFrom<=? AND (ValidTo IS NULL OR ?<=ValidTo) THEN 1 ELSE 0 END AS selectable,
                  CAST(NULL AS BIGINT) AS accountId,CONVERT(VARCHAR(30),Rate) AS rate FROM dbo.M_TaxCode ORDER BY Code,ValidFrom
                """,documentDate,documentDate),
            options("""
                SELECT Customer_ID AS id,Customer_Code AS code,Customer_Name AS name,Customer_Active AS selectable,
                  CAST(NULL AS BIGINT) AS accountId,CAST(NULL AS VARCHAR(30)) AS rate FROM dbo.M_Customer ORDER BY Customer_Code
                """),
            options("""
                SELECT Supplier_ID AS id,Supplier_Code AS code,Supplier_Name AS name,Supplier_Active AS selectable,
                  CAST(NULL AS BIGINT) AS accountId,CAST(NULL AS VARCHAR(30)) AS rate FROM dbo.M_Supplier ORDER BY Supplier_Code
                """),
            options("""
                SELECT b.BankAccount_ID AS id,b.Code AS code,b.AccountHolderName AS name,
                  CASE WHEN b.Active=1 AND a.Active=1 THEN 1 ELSE 0 END AS selectable,
                  b.Account_ID AS accountId,CAST(NULL AS VARCHAR(30)) AS rate
                FROM dbo.M_BankAccount b JOIN dbo.M_Account a ON a.Account_ID=b.Account_ID ORDER BY b.Code
                """));
    }
}
