package com.erp.online.estimateSampleRequest.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.erp.online.estimateSampleRequest.application.EstimateSampleRequestService;
import com.erp.online.estimateSampleRequest.application.dto.EstimateSampleRequestRequest;
import com.erp.online.estimateSampleRequest.application.dto.EstimateSampleRequestResponse;
import com.erp.online.estimateSampleRequest.repository.EstimateSampleRequestRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sample-requests")
@Validated
public class EstimateSampleRequestController {

    private final EstimateSampleRequestService service;

    public EstimateSampleRequestController(EstimateSampleRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstimateSampleRequestResponse create(@Valid @RequestBody EstimateSampleRequestRequest request, java.security.Principal principal) {
        return service.create(request, principal.getName());
    }

    @GetMapping 
    public Page<EstimateSampleRequestResponse.ListItem> findAll(
        @PageableDefault(size = 20) Pageable pageable
    ) {
        // 一覧は依頼日降順。同じ日付はID降順で順序を固定する。
        Pageable fixedPageable = PageRequest.of(
            pageable.getPageNumber(), 
            Math.min(pageable.getPageSize(), 100),  
            Sort.by(Sort.Order.desc("requestDate"), Sort.Order.desc("id")));
            
        return service.findAll(fixedPageable);
    }

    @GetMapping("/{id}")
    public EstimateSampleRequestResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

}
