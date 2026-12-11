package com.erp.online.accounting.journal.domain;

public class RuleViolation extends RuntimeException {
    private final String code;

    public RuleViolation(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }

    // require(status == AccountingStatus.DRAFT && sourceType == SourceType.MANUAL, "IMMUTABLE", "転記済み・自動仕訳は編集できません。");
    public static void require(boolean condition, String code, String message) {
        if (!condition)
            throw new RuleViolation(code, message);
    }

    
}
