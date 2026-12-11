package com.erp.online.productiondashboard.application.dto;


import java.time.Clock;
import java.time.LocalDate;

public record ProductionDashboardFilter(
        LocalDate from,
        LocalDate to,
        Long projectId,
        Long factoryId,
        Status status,
        String keyword) {
    public enum Status {
        ALL,
        NOT_STARTED,
        IN_PROGRESS,
        DELAYED,
        COMPLETED
    }

    public static ProductionDashboardFilter normalize(
            LocalDate from,
            LocalDate to,
            Long projectId,
            Long factoryId,
            Status status,
            String keyword,
            Clock clock) {

        LocalDate today = LocalDate.now(clock);
        LocalDate normalizedFrom = from != null
                ? from
                : today.withDayOfMonth(1);
        LocalDate normalizedTo = to != null
                ? to
                : today.withDayOfMonth(today.lengthOfMonth());

        if (normalizedFrom.isAfter(normalizedTo)) {
            throw new IllegalArgumentException(
                    "開始日は終了日以前にしてください。");
        }

        if (normalizedFrom.plusYears(1)
                .isBefore(normalizedTo)) {
            throw new IllegalArgumentException(
                    "検索期間は1年以内にしてください。");
        }

        validatePositive(projectId, "projectId");
        validatePositive(factoryId, "factoryId");

        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        if (normalizedKeyword.length() > 100) {
            throw new IllegalArgumentException(
                    "検索キーワードは100文字以内にしてください。");
        }
        return new ProductionDashboardFilter(
                normalizedFrom,
                normalizedTo,
                projectId,
                factoryId,
                status != null ? status : Status.ALL,
                normalizedKeyword);
    }

    public boolean hasProjectFilter() {
        return projectId != null;
    }

    public boolean hasFactoryFilter() {
        return factoryId != null;
    }

    public boolean hasStatusFilter() {
        return status != Status.ALL;
    }

    public boolean hasKeyword() {
        return !keyword.isBlank();
    }

    private static void validatePositive(
            Long value,
            String propertyName) {
        if (value != null && value <= 0) {
            throw new IllegalArgumentException(
                    propertyName + "は1以上で指定してください。");
        }
    }

}
