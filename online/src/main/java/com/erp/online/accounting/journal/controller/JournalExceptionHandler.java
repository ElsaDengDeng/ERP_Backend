package com.erp.online.accounting.journal.controller;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.erp.online.accounting.journal.domain.RuleViolation;

/** 仕訳の業務エラーを画面で表示できるJSONとして返す。 */
@RestControllerAdvice(assignableTypes = JournalController.class)
public class JournalExceptionHandler {
    @ExceptionHandler(RuleViolation.class)
    public ResponseEntity<Map<String, Object>> ruleViolation(RuleViolation error) {
        var status = switch (error.code()) {
            case "STALE_VERSION", "DUPLICATE_NO" -> HttpStatus.CONFLICT;
            case "WORKFLOW_NOT_CONFIGURED" -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return ResponseEntity.status(status).body(Map.of(
            "status", status.value(), "code", error.code(), "message", error.getMessage()));
    }
}
