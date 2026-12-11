package com.erp.online.accounting.journal.application;

import com.erp.online.accounting.journal.application.dto.JournalModels.View;

/** 実装を既存の認証・役割へ接続する。View=nullは機能単位の権限確認。 */
public interface JournalAccess {
    enum Operation {
        READ, CREATE, EDIT, SUBMIT, APPROVE, REJECT, WITHDRAW, POST, REVERSE, SELF_APPROVE
    }

    boolean allowed(String actor, Operation operation, View journal);
}
