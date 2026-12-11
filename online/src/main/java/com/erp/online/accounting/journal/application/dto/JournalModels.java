package com.erp.online.accounting.journal.application.dto;

import jakarta.validation.Valid;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class JournalModels {
        private JournalModels() {
        }

        public record Draft(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,40}") String journalNo,
                        @NotNull @Positive Long fiscalPeriodId, @NotNull LocalDate documentDate,
                        @NotNull LocalDate postingDate, @NotBlank @Size(max = 500) String description,
                        @NotNull @Size(max = 200) List<@NotNull @Valid LineInput> lines) {
        }

        public record LineInput(@Positive int lineNo, @NotNull @Positive Long accountId, @Positive Long subAccountId,
                        @JsonProperty("lineDescription") @Size(max = 500) String description,
                        @JsonProperty("debitAmount") @NotNull @DecimalMin("0") @Digits(integer = 17, fraction = 2) BigDecimal debit,
                        @JsonProperty("creditAmount") @NotNull @DecimalMin("0") @Digits(integer = 17, fraction = 2) BigDecimal credit,
                        @Positive Long taxCodeId, @Positive Long customerId, @Positive Long supplierId,
                        @Positive Long bankAccountId, LocalDate dueDate) {
        }

        public record Update(@NotBlank @Pattern(regexp = "[0-9a-fA-F]{16}") String expectedVersion,
                        @NotNull @Valid Draft draft, @NotBlank @Size(max = 500) String reason, UUID traceId) {
        }

        public record Action(@NotBlank @Pattern(regexp = "[0-9a-fA-F]{16}") String expectedVersion,
                        @Size(max = 500) String reason, UUID traceId) {
        }

        public record PostRequest(@NotBlank @Pattern(regexp = "[0-9a-fA-F]{16}") String expectedVersion,
                        @NotNull UUID requestKey, UUID traceId) {
        }

        public record Reverse(@NotBlank @Pattern(regexp = "[0-9a-fA-F]{16}") String expectedVersion,
                        @NotNull @Positive Long fiscalPeriodId, @NotNull LocalDate postingDate,
                        @NotBlank @Size(max = 500) String reason, UUID traceId) {
        }

        public record LineView(Long id, int lineNo, Long accountId, Long subAccountId,
                        @JsonProperty("lineDescription") String description,
                        @JsonProperty("debitAmount") BigDecimal debit, @JsonProperty("creditAmount") BigDecimal credit,
                        Long taxCodeId, @JsonProperty("taxRateSnapshot") BigDecimal taxRate, Long customerId,
                        Long supplierId, Long bankAccountId, LocalDate dueDate) {
        }

        public record View(Long id, String journalNo, Long fiscalPeriodId, LocalDate documentDate,
                        LocalDate postingDate, String description, String currencyCode, String sourceType,
                        @JsonProperty("status") String accountingStatus, String approvalStatus, long financialRevision,
                        Long approvedRevision, String version, String submittedBy, String approvedBy,
                        OffsetDateTime postedAt, String postedBy, Long originalJournalId, String reversalReason,
                        BigDecimal debitTotal, BigDecimal creditTotal, List<LineView> lines) {
                @JsonProperty("balanceDifference")
                public BigDecimal balanceDifference() {
                        return debitTotal.subtract(creditTotal);
                }
        }

        public record Summary(Long id, String journalNo, LocalDate documentDate, LocalDate postingDate,
                        String description, @JsonProperty("status") String accountingStatus, String approvalStatus,
                        long financialRevision, String sourceType, BigDecimal debitTotal, BigDecimal creditTotal) {
        }

        public record PageView<T>(List<T> content, int number, int size, long totalElements, int totalPages) {
        }

        public record Issue(String code, String message) {
        }

        public record Simulation(View journal, List<Issue> issues) {
        }

        public record EventView(Long id, Long journalId, long eventVersion, String status, int attempts, String error,
                        UUID requestKey) {
        }
}
