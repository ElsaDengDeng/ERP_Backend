package com.erp.online.master.application.dto;

import java.util.List;

public record SampleRequestOptionsResponse(List<suppliers> suppliers, List<products> products) {
    public record suppliers(Long id, String code, String name) {
    }

    public record products(Long id, String code, String name, String defaultUnitCode) {
    }
}
