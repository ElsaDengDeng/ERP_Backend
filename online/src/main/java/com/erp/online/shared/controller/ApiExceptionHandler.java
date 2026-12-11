package com.erp.online.shared.controller;

import java.time.Instant;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.erp.online.shared.exception.ApiBusinessException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class ApiExceptionHandler {

        @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
        public ResponseEntity<ApiErrorResponse> handleAccessDenied(Exception exception, HttpServletRequest request) {
                return error(HttpStatus.FORBIDDEN, "この操作の権限がありません。", request);
        }

        @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
        public ResponseEntity<ApiErrorResponse> handleUnauthenticated(Exception exception, HttpServletRequest request) {
                return error(HttpStatus.UNAUTHORIZED, "認証が必要です。", request);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException exception,
                        HttpServletRequest request) {
                return badRequest(exception.getMessage(), request);
        }

        @ExceptionHandler(ConstraintViolationException.class)
        public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception,
                        HttpServletRequest request) {
                String details = exception.getConstraintViolations().stream()
                                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage()).sorted()
                                .collect(Collectors.joining(", "));
                String message = details.isBlank() ? exception.getMessage() : exception.getMessage() + " " + details;
                return badRequest(message, request);
        }

        private ResponseEntity<ApiErrorResponse> badRequest(String message, HttpServletRequest request) {
                HttpStatus status = HttpStatus.BAD_REQUEST;
                return ResponseEntity.status(status).body(new ApiErrorResponse(Instant.now(), status.value(),
                                status.getReasonPhrase(), message, request.getRequestURI()));
        }

        @ExceptionHandler(ApiBusinessException.class)
        public ResponseEntity<ApiErrorResponse> handleBusiness(ApiBusinessException exception,
                        HttpServletRequest request) {

                return error(exception.getStatus(), exception.getMessage(), request);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiErrorResponse> handleRequestValidation(MethodArgumentNotValidException exception,
                        HttpServletRequest request) {

                String message = exception.getBindingResult().getFieldErrors().stream()
                                .map(error -> error.getField() + ": " + error.getDefaultMessage()).sorted()
                                .collect(Collectors.joining(", "));

                return error(HttpStatus.BAD_REQUEST, message, request);
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpMessageNotReadableException exception,
                        HttpServletRequest request) {

                return error(HttpStatus.BAD_REQUEST, "JSON形式、日付、数値の入力を確認してください。", request);
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ApiErrorResponse> handleIntegrityViolation(DataIntegrityViolationException exception,
                        HttpServletRequest request) {

                return error(HttpStatus.CONFLICT, "番号の重複、または関連データとの整合性により保存できません。", request);
        }

        private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String message, HttpServletRequest request) {

                return ResponseEntity.status(status).body(new ApiErrorResponse(Instant.now(), status.value(),
                                status.getReasonPhrase(), message, request.getRequestURI()));
        }
}
