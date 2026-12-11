package com.erp.online.accounting.journal.domain;

import java.math.BigDecimal;
import java.util.*;

import com.erp.online.accounting.journal.application.dto.JournalModels.*;

import static com.erp.online.accounting.journal.domain.RuleViolation.require;

public final class JournalRules {
    private static final BigDecimal MAX = new BigDecimal("99999999999999999");

    private JournalRules() {
    }

    public static void validateDraft(Draft d) {
        if (d == null || d.journalNo() == null || !d.journalNo().matches("[A-Za-z0-9_-]{1,40}"))
            throw new IllegalArgumentException("仕訳番号は40桁以内の英数字・ハイフン・アンダースコアです。");

        if (d.fiscalPeriodId() == null || d.fiscalPeriodId() <= 0 || d.documentDate() == null || d.postingDate() == null
                || d.description() == null || d.description().isBlank() || d.description().length() > 500
                || d.lines() == null || d.lines().size() > 200)
            throw new IllegalArgumentException("仕訳ヘッダまたは明細数が不正です。");

        Set<Integer> numbers = new HashSet<>();

        for (var l : d.lines()) {
            if (l == null || l.lineNo() <= 0 || !numbers.add(l.lineNo()) || l.accountId() == null || l.accountId() <= 0)
                throw new IllegalArgumentException("行番号または科目IDが不正です。");

            amount(l.debit());
            amount(l.credit());
            if ((l.debit().signum() > 0) == (l.credit().signum() > 0))
                throw new IllegalArgumentException("各明細は借方・貸方の片方に正数が必要です。");

            if (l.customerId() != null && l.supplierId() != null)
                throw new IllegalArgumentException("顧客と仕入先は併記できません。");

            if (l.description() != null && l.description().length() > 500)
                throw new IllegalArgumentException("明細摘要は500文字以内です。");

        }

    }

    private static void amount(BigDecimal amount) {
        if (amount == null || amount.signum() < 0 || amount.compareTo(MAX) > 0
                || amount.stripTrailingZeros().scale() > 0)
            throw new IllegalArgumentException("金額は17桁以内の整数円です。小数円を丸めて登録しません。");
    }

    /**
     * 転記が借借一致しているかを確認します。
     * @param lines 転記の明細。
     */
    public static void requireBalanced(List<LineView> lines) {
        var debit = lines.stream().map(LineView::debit).reduce(BigDecimal.ZERO, BigDecimal::add);
        var credit = lines.stream().map(LineView::credit).reduce(BigDecimal.ZERO, BigDecimal::add);
        require(lines.size() >= 2 && debit.signum() > 0 && debit.compareTo(credit) == 0, "UNBALANCED",
                "転記には2行以上、正の借方合計、貸借一致が必要です。");
    }

    public static String reason(String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 500)
            throw new IllegalArgumentException("500文字以内の理由が必要です。");
        return reason;
    }

}
