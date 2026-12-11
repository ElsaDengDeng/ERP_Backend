package com.erp.online.processinginstruction.controller;

import com.erp.online.processinginstruction.application.ProcessingInstructionDraftService;
import com.erp.online.processinginstruction.application.ProcessingInstructionService;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionDraftResponse;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionListPageResponse;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionResponse;
import jakarta.validation.Valid;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/processing-instructions")
public class ProcessingInstructionController {

    private final ProcessingInstructionService service;
    private final ProcessingInstructionDraftService draftService;

    public ProcessingInstructionController(
        ProcessingInstructionService service,
        ProcessingInstructionDraftService draftService
    ) {
        this.service = service;
        this.draftService = draftService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProcessingInstructionResponse create(
        @Valid
        @RequestBody ProcessingInstructionRequest request, java.security.Principal principal
    ) {
        return service.create(
            request,
            principal.getName()
        );
    }

    @GetMapping("/{id}")
    public ProcessingInstructionResponse findById(
        @PathVariable Long id
    ) {
        return service.findById(id);
    }

    @GetMapping("/draft")
    public ProcessingInstructionDraftResponse prepareDraft(@RequestParam Long purchaseOrderId) {
        return draftService.prepare(purchaseOrderId);
    }

    @GetMapping
    public ProcessingInstructionListPageResponse findAll(
        @PageableDefault(
            size = 10,
            sort = "id",
            direction = Sort.Direction.DESC
        )
        Pageable pageable
    ) {
        return ProcessingInstructionListPageResponse.from(service.findAll(pageable));
    }
    
}
