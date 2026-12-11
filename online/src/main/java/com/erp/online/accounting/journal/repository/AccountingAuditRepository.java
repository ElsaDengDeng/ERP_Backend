package com.erp.online.accounting.journal.repository;

import org.springframework.data.repository.Repository;

import com.erp.online.accounting.journal.domain.AccountingAuditLog;

// アプリAPIに更新・削除メソッドを公開しない。DB側でも追記専用にする。
public interface AccountingAuditRepository extends Repository<AccountingAuditLog,Long> {
    AccountingAuditLog save(AccountingAuditLog log);
}
