package com.erp.online.accounting.journal.repository;

import org.springframework.stereotype.Component;
import com.erp.online.accounting.journal.application.dto.JournalModels.*;
import com.erp.online.accounting.journal.domain.JournalRules;
import com.erp.online.accounting.journal.application.JournalLedger;

import org.springframework.jdbc.core.namedparam.*;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDate;
import java.util.*;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.erp.online.accounting.journal.domain.RuleViolation;

import static com.erp.online.accounting.journal.domain.RuleViolation.require;

@Component
public class SqlJournalLedger implements JournalLedger {
    private final NamedParameterJdbcTemplate jdbc;

    public SqlJournalLedger(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private MapSqlParameterSource p(String name, Object value) {
        return new MapSqlParameterSource(name, value);
    }

    private Map<String, Object> one(String sql, MapSqlParameterSource p, String code, String message) {
        var rows = jdbc.queryForList(sql, p);
        require(rows.size() == 1, code, message);
        return rows.getFirst();
    }

    private boolean yes(Object value) {
        return Boolean.TRUE.equals(value) || (value instanceof Number n && n.intValue() == 1);
    }

    public Map<Integer, BigDecimal> taxRates(Draft draft) {
        var rates = new HashMap<Integer, BigDecimal>();
        for (var l : draft.lines()) {
            if (l.taxCodeId() != null) {
                var row = one("""
                        SELECT Rate FROM dbo.M_TaxCode WITH(HOLDLOCK)
                        WHERE TaxCode_ID=:id AND ValidFrom<=:date
                        AND (ValidTo IS NULL OR ValidTo>=:date)
                        """, p("id", l.taxCodeId()).addValue("date", draft.documentDate()), "TAX_DATE",
                        "伝票日に有効な税区分がありません。");

                rates.put(l.lineNo(), (BigDecimal) row.get("Rate"));
            }
        }
        return rates;
    }

    /**
     * 会計期間を検証します。
     * 
     * @param periodId    会計期間ID
     * @param postingDate 転記日
     * @param mustBeOpen  期間がオープンである必要があるか
     */
    public void validatePeriod(long periodId, LocalDate postingDate, boolean mustBeOpen) {
        var row = one("""
                SELECT p.StartDate, p.EndDate, p.Status PeriodStatus, y.Status YearStatus
                FROM dbo.M_FiscalPeriod p WITH(UPDLOCK, HOLDLOCK)
                JOIN dbo.M_FiscalYear y WITH(UPDLOCK, HOLDLOCK) ON p.FiscalYear_ID=y.FiscalYear_ID
                WHERE p.FiscalPeriod_ID=:id
                """, p("id", periodId), "PERIOD_MISSING", "会計期間がありません。");

        require("OPEN".equals(row.get("PeriodStatus")) && "OPEN".equals(row.get("YearStatus")), "PERIOD_CLOSED",
                "会計年度・期間が締め済みです。");
        var start = ((java.sql.Date) row.get("StartDate")).toLocalDate();
        var end = ((java.sql.Date) row.get("EndDate")).toLocalDate();
        require(!postingDate.isBefore(start) && !postingDate.isAfter(end), "PERIOD_DATE", "転記日が会計期間の範囲外です。");
    }

    /**
     * 消込・照合と競合する会計処理を直列化する。
     *
     * 呼出元のトランザクションに参加し、 ロックをCOMMIT/ROLLBACKまで保持する。
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockConsumption() {
        require(TransactionSynchronizationManager.isActualTransactionActive(), "LOCK_TX_REQUIRED",
                "会計ロックにはトランザクションが必要です。");

        Integer result = jdbc.getJdbcTemplate().execute((ConnectionCallback<Integer>) connection -> {

            require(!connection.getAutoCommit(), "LOCK_TX_REQUIRED", "会計ロックの接続が自動コミットになっています。");

            /*
             * SQL Server側のトランザクションを開始する。
             *
             * 今回のJDBC環境では、DECLARE/EXECだけでは DB側のトランザクションが開始されない。
             * FROM句を持つSELECTを実行し、物理トランザクションを開始する。
             *
             * TOP(0)なので仕訳データは取得・変更しない。 手動のBEGIN TRANSACTIONは追加しない。
             */
            try (var statement = connection.prepareStatement("""
                    SELECT TOP (0) [Journal_ID]
                    FROM dbo.T_Journal
                    """); var rows = statement.executeQuery()) {
                // トランザクション開始のためのクエリ。
            }

            // 同じ接続でDB側のトランザクションを確認する。
            try (var statement = connection.prepareStatement("SELECT @@TRANCOUNT");
                    var rows = statement.executeQuery()) {

                require(rows.next() && rows.getInt(1) > 0, "LOCK_TX_REQUIRED", "SQL Serverのトランザクションが開始されていません。");
            }

            // 戻り値はCallableStatementの出力パラメーターで取得する。
            try (var call = connection.prepareCall("{? = call sys.sp_getapplock(?, ?, ?, ?)}")) {

                call.registerOutParameter(1, Types.INTEGER);
                call.setString(2, "ERP.Accounting.Clearing");
                call.setString(3, "Exclusive");
                call.setString(4, "Transaction");
                call.setInt(5, 10000);

                call.execute();

                int returnCode = call.getInt(1);

                require(!call.wasNull(), "LOCK_CALL_ERROR", "会計ロックの戻り値を取得できません。");

                return returnCode;
            }
        });

        require(result != null, "LOCK_CALL_ERROR", "会計ロックの実行結果がありません。");

        if (result >= 0) {
            return;
        }

        // 原因を区別し、すべてをタイムアウトとして扱わない。
        throw switch (result) {
        case -1 -> new RuleViolation("LOCK_TIMEOUT", "消込・照合処理のロック待機がタイムアウトしました。再実行してください。");

        case -2 -> new RuleViolation("LOCK_CANCELLED", "会計ロックの取得がキャンセルされました。");

        case -3 -> new RuleViolation("LOCK_DEADLOCK", "会計ロックでデッドロックが発生しました。再実行してください。");

        default -> new RuleViolation("LOCK_CALL_ERROR", "会計ロックの取得処理に失敗しました。returnCode=" + result);
        };
    }

    /**
     * 転記を検証します。
     * 
     * @param j 仕訳ビュー
     */
    public void validatePosting(View j) {
        require("JPY".equals(j.currencyCode()), "CURRENCY", "初期版はJPYのみです。");
        JournalRules.requireBalanced(j.lines());

        validatePeriod(j.fiscalPeriodId(), j.postingDate(), true);

        for (var l : j.lines().stream().sorted(Comparator.comparing(LineView::accountId)).toList()) {
            var a = one("""
                    SELECT Active, DirectPostingAllowed, ReconciliationType
                    FROM dbo.M_Account WITH(HOLDLOCK) WHERE Account_ID=:id
                    """, p("id", l.accountId()), "ACCOUNT_MISSING", "科目がありません。");

            require(yes(a.get("Active")) && yes(a.get("DirectPostingAllowed"))
                    && "NONE".equals(a.get("ReconciliationType")), "ACCOUNT_BLOCKED", "無効科目・直接入力不可科目・統制勘定には手入力できません。");

            if (l.subAccountId() != null) {
                one("""
                        SELECT SubAccount_ID FROM dbo.M_SubAccount WITH(HOLDLOCK)
                        WHERE SubAccount_ID=:id AND Account_ID=:accountId AND Active=1
                        """, p("id", l.subAccountId()).addValue("accountId", l.accountId()), "SUB_ACCOUNT",
                        "補助科目の組合せが不正です。");
            }

            if (l.customerId() != null) {
                one("""
                        SELECT Customer_ID FROM dbo.M_Customer WITH(HOLDLOCK)
                        WHERE Customer_ID=:id AND Active=1
                        """, p("id", l.customerId()), "CUSTOMER", "顧客が無効です。");
            }

            if (l.supplierId() != null) {
                one("""
                        SELECT Supplier_ID FROM dbo.M_Supplier WITH(HOLDLOCK)
                        WHERE Supplier_ID=:id AND Supplier_Active=1
                        """, p("id", l.supplierId()), "SUPPLIER", "仕入先が無効です。");
            }

            if (l.taxCodeId() != null) {
                var t = one("""
                        SELECT Rate FROM dbo.M_TaxCode WITH(HOLDLOCK)
                        WHERE TaxCode_ID=:id AND ValidFrom<=:date
                        AND (ValidTo IS NULL OR ValidTo>=:date)
                        """, p("id", l.taxCodeId()).addValue("date", j.documentDate()), "TAX_DATE", "税区分の適用日が不正です。");

                require(l.taxRate() != null && l.taxRate().compareTo((BigDecimal) t.get("Rate")) == 0, "TAX_RATE",
                        "保存した税率と税区分が一致しません。");
            } else {
                require(l.taxRate() == null, "TAX_RATE", "税区分なしの税率は指定できません。");
            }

            if (l.bankAccountId() != null) {
                one("""
                        SELECT BankAccount_ID FROM dbo.M_BankAccount WITH(HOLDLOCK)
                        WHERE BankAccount_ID=:id AND Account_ID=:account AND CurrencyCode='JPY' AND Active=1
                        """, p("id", l.bankAccountId()).addValue("accountId", l.accountId()), "BANK_ACCOUNT",
                        "銀行口座と科目が一致しないか無効です。");
            }

        }
    }

    public void requireNotConsumed(long journalId) {
        // 既存の消込テーブルがなければ安全と見なさず停止する。
        Integer installed = jdbc.queryForObject("""
                SELECT CASE WHEN OBJECT_ID(N'dbo.E_ClearingAllocation',N'U') IS NULL THEN 0 ELSE 1 END
                """, Map.of(), Integer.class);

        require(Integer.valueOf(1).equals(installed), "CLEARING_NOT_INSTALLED", "消込状態の確認基盤が未導入です。");

        Long count = jdbc.queryForObject("""
                SELECT COUNT_BIG(*)
                FROM dbo.E_ClearingAllocation a WITH(HOLDLOCK)
                JOIN dbo.E_Clearing c WITH(HOLDLOCK) ON c.Clearing_ID=a.Clearing_ID
                JOIN dbo.T_JournalLine l WITH(HOLDLOCK) ON l.JournalLine_ID=a.JournalEntryLine_ID
                WHERE l.Journal_ID=:id AND c.StatusCode=N'POSTED'
                """, p("id", journalId), Long.class);

        require(count != null && count == 0, "CLEARED", "先に元仕訳の消込を解除してください。");

        Integer bankInstalled = jdbc.queryForObject("""
                SELECT CASE WHEN OBJECT_ID(N'dbo.E_BankReconciliation',N'U') IS NULL THEN 0 ELSE 1 END
                """, Map.of(), Integer.class);

        if (Integer.valueOf(1).equals(bankInstalled)) {
            Long bankCount = jdbc.queryForObject("""
                    SELECT COUNT_BIG(*)
                    FROM dbo.E_BankReconciliation r WITH(HOLDLOCK)
                    JOIN dbo.T_JournalLine l WITH(HOLDLOCK) ON l.JournalLine_ID=r.JournalEntryLine_ID
                    WHERE l.Journal_ID=:id AND r.StatusCode=N'POSTED'
                    """, p("id", journalId), Long.class);
            require(bankCount != null && bankCount == 0, "BANK_ACCOUNT_INSTALLED", "銀行口座が既に登録されています。");
        }
    }

}
