package com.erp.online.project.application.dto;

import java.util.List;

public record ProjectTabResponse<T>(
        ProjectTabType tabType,
        Long totalCount,
        List<T> items) {

}
