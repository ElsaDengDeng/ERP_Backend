package com.erp.online.accounting.journal.application;

import java.util.UUID;

import com.erp.online.accounting.journal.application.dto.JournalModels.View;

/**
 * 既存F_Workflow*基盤へのアダプタ。全メソッドは呼出元と同じDBトランザクションに参加する。
 * AFTER_TRANSITIONアクションから再びJournalServiceの同じコマンドを呼ばない。
 */
public interface JournalApprovalWorkflow {

    void transition(String action,View before,View after,String actor,UUID traceId);

    // 承認履歴・対象financialRevision・承認の有効性を確認。必要な証跡もロックする。
    void verifyApproved(View journal);
}
