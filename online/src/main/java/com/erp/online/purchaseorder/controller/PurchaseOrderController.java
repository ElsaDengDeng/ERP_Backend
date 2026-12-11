package com.erp.online.purchaseorder.controller;

import com.erp.online.purchaseorder.application.PurchaseOrderService;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderApprovalRequest;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderListPageResponse;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderRequest;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderResponse;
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


@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;


    public PurchaseOrderController(
        PurchaseOrderService purchaseOrderService
    ) {
        this.purchaseOrderService = purchaseOrderService;
    }


    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse create(
        @Valid @RequestBody PurchaseOrderRequest request, java.security.Principal principal
    ) {
        return purchaseOrderService.create(request, principal.getName());
    }

    @GetMapping("/{id}")
    public PurchaseOrderResponse findById(
        @PathVariable Long id
    ) {
        return purchaseOrderService.findById(id);
    }

    @PostMapping("/{id}/approve")
    public PurchaseOrderResponse approve(
        @PathVariable Long id,
        @Valid 
        @RequestBody 
        PurchaseOrderApprovalRequest request, java.security.Principal principal
    ) {
        return purchaseOrderService.approve(id, request.processingInstruction(), principal.getName());
    }

    @GetMapping
    public PurchaseOrderListPageResponse findAll(
        @PageableDefault(size = 20, sort = "orderDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return PurchaseOrderListPageResponse.from(purchaseOrderService.findAll(pageable));
    }
    
}
