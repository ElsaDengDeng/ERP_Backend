package com.erp.online.accounting.journal.application;

import com.erp.online.accounting.journal.application.dto.JournalModels.View;
import com.erp.online.security.AuthorizationService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import java.util.Locale;

/** 会社帰属未移行の仕訳。全社業務ロールの明示的な旧データ許可を必須とする。 */
@Component
@Primary
public class DatabaseJournalAccess implements JournalAccess {
    private final AuthorizationService authorization;
    public DatabaseJournalAccess(AuthorizationService authorization) { this.authorization=authorization; }
    @Override public boolean allowed(String actor,Operation operation,View journal) {
        if (operation == Operation.SELF_APPROVE) {
            return authorization.systemAllowed(actor,"role_assignment","manage")
                && authorization.legacyAllowed(actor,"journal","approve");
        }
        // 非同期転記でもDBに保存した依頼者の現在の権限を再評価する。
        return operation!=null && authorization.legacyAllowed(actor,"journal",operation.name().toLowerCase(Locale.ROOT));
    }
}
