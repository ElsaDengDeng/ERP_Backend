package com.erp.online.accounting.journal.application;

import com.erp.online.accounting.journal.application.dto.JournalModels.View;
import com.erp.online.accounting.journal.application.dto.JournalResponse;

/**
 * 認証・権限・承認証跡を既存基盤へ接続するポート。 actorはHTTPリクエスト本文ではなく認証済みPrincipalから取得する。
 */
public interface JournalPolicy {
    enum Operation {
        READ, CREATE, EDIT, POST
    }

    boolean allowed(String actor, Operation operation, View journal);

    /**
     * 同一トランザクションで、承認済み改訂番号/内容と現在の伝票を検証する。 Workflowが終了したことだけでは承認と判断しない。
     */
    void verifyPostingApproval(View lockedJournal, String actor);

    /**
     * nullは機能単位、非nullは対象ヘッダ単位の認可。 旧Policy実装のまま権限検証を省略しないよう、既定値は拒否。
     * このServiceの一覧は単一会社・全仕訳参照権限を前提とする。
     */
    default boolean allowedHeader(String actor, Operation operation, JournalResponse journal) {
        return false;
    }
}
