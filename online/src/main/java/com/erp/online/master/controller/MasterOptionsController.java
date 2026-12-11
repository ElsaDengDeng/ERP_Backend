package com.erp.online.master.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.erp.online.master.application.SampleRequestOptionsService;
import com.erp.online.master.application.dto.SampleRequestOptionsResponse;

@RestController
@RequestMapping("/api/masters")
public class MasterOptionsController {
    private final SampleRequestOptionsService service;

    public MasterOptionsController(SampleRequestOptionsService service) {
        this.service = service;
    }

    @GetMapping("/sample-request-options")
    public SampleRequestOptionsResponse getSampleRequestOptions() {
        return service.getOptions();
    }
}
