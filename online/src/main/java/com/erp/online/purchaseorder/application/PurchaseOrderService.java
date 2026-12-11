package com.erp.online.purchaseorder.application;

import com.erp.online.master.domain.Product;
import com.erp.online.master.domain.Project;
import com.erp.online.master.domain.Supplier;
import com.erp.online.processinginstruction.application.dto.ProcessingInstructionRequest;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderListResponse;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderRequest;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderResponse;
import com.erp.online.purchaseorder.domain.PurchaseOrder;
import com.erp.online.purchaseorder.domain.PurchaseOrderDetail;
import com.erp.online.purchaseorder.domain.PurchaseOrderDomainService;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.shared.BusinessTypes;
import com.erp.online.shared.WorkflowEvents;
import com.erp.online.workflow.application.WorkflowEngine;
import com.erp.online.workflow.domain.WorkflowDefinition;
import com.erp.online.workflow.domain.WorkflowDefinitionValidator;
import com.erp.online.workflow.domain.WorkflowExecutionContext;
import com.erp.online.workflow.repository.WorkflowDefinitionRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PurchaseOrderService {
        private final com.erp.online.security.AuthorizationService authorization;
        private final com.erp.online.security.PurchaseOrderAuthorization purchaseOrderAuthorization;
        private final WorkflowEngine workflowEngine;
        private final PurchaseOrderRepository purchaseOrderRepository;
        private final PurchaseOrderDomainService purchaseOrderDomainService;
        private final WorkflowDefinitionRepository workflowDefinitionRepository;
        private final WorkflowDefinitionValidator workflowDefinitionValidator;

        @PersistenceContext
        private EntityManager entityManager;

        public PurchaseOrderService(
                        PurchaseOrderRepository purchaseOrderRepository,
                        PurchaseOrderDomainService purchaseOrderDomainService,
                        WorkflowEngine workflowEngine,
                        WorkflowDefinitionRepository workflowDefinitionRepository,
                        WorkflowDefinitionValidator workflowDefinitionValidator,
                        com.erp.online.security.AuthorizationService authorization,
                        com.erp.online.security.PurchaseOrderAuthorization purchaseOrderAuthorization) {
                this.authorization = authorization;
                this.purchaseOrderAuthorization = purchaseOrderAuthorization;
                this.purchaseOrderRepository = purchaseOrderRepository;
                this.purchaseOrderDomainService = purchaseOrderDomainService;
                this.workflowEngine = workflowEngine;
                this.workflowDefinitionRepository = workflowDefinitionRepository;
                this.workflowDefinitionValidator = workflowDefinitionValidator;
        }

        @Transactional
        public PurchaseOrderResponse create(PurchaseOrderRequest request, String userId) {
                var principal = authorization.currentUser();
                if (request.companyId()!=null || !authorization.legacyAllowed("purchase_order","create"))
                    authorization.requireData("purchase_order", "create", new com.erp.online.security.AuthorizationService.DataTarget(
                        request.companyId(), request.departmentId(), principal.userId()));
                userId = principal.userCode();
                if (purchaseOrderRepository.existsByPurchaseOrderNo(
                                request.purchaseOrderNo())) {
                        throw new IllegalArgumentException(
                                        "製品発注番号は既に存在します。");
                }

                Project project = entityManager.getReference(
                                Project.class,
                                request.projectId());

                Supplier supplier = entityManager.getReference(
                                Supplier.class,
                                request.supplierId());

                PurchaseOrder purchaseOrder = new PurchaseOrder(
                                request.purchaseOrderNo(),
                                project,
                                supplier,
                                request.orderDate(),
                                request.currencyCode(),
                                request.paymentTermCode(),
                                request.deliveryTermCode(),
                                request.remarks(),
                                userId);

                for (PurchaseOrderRequest.Detail requestDetail : request.details()) {

                        Product product = entityManager.getReference(
                                        Product.class,
                                        requestDetail.productId());

                        PurchaseOrderDetail detail = new PurchaseOrderDetail(
                                        requestDetail.lineNo(),
                                        product,
                                        requestDetail.orderedQuantity(),
                                        requestDetail.unitCode(),
                                        requestDetail.unitPrice(),
                                        requestDetail.requestedDeliveryDate(),
                                        requestDetail.remarks(),
                                        userId);

                        purchaseOrder.addDetail(detail);
                }

                purchaseOrderDomainService.validateDetails(purchaseOrder.getDetails());

                PurchaseOrder saved = purchaseOrderRepository.save(purchaseOrder);
                purchaseOrderAuthorization.assignCreated(saved.getId(), request.companyId(), request.departmentId());
                // 定義の登録・検証とInstance開始はEngineに集約する。
                workflowEngine.startWorkflow(BusinessTypes.PURCHASE_ORDER, saved.getId());
                                                        
                return toResponse(saved);
        }

        @Transactional(readOnly = true)
        public PurchaseOrderResponse findById(Long id) {
                purchaseOrderAuthorization.require(id, "read", false);

                PurchaseOrder purchaseOrder = purchaseOrderRepository
                                .findWithDetailsById(id)
                                .orElseThrow(
                                                () -> new IllegalArgumentException(
                                                                "PurchaseOrderが存在しません: " + id));

                return toResponse(purchaseOrder);
        }

        @Transactional
        public PurchaseOrderResponse approve(
                        Long purchaseOrderId,
                        ProcessingInstructionRequest processingInstructionRequest, String userId) {
                purchaseOrderAuthorization.require(purchaseOrderId, "approve", true);
                userId = authorization.currentUser().userCode();
                PurchaseOrder purchaseOrder = purchaseOrderRepository
                                .findWithDetailsById(purchaseOrderId)
                                .orElseThrow(
                                                () -> new IllegalArgumentException(
                                                                "PurchaseOrderが存在しません: " + purchaseOrderId));

                purchaseOrder.approve(userId);

                WorkflowExecutionContext context = new WorkflowExecutionContext(
                                null,
                                BusinessTypes.PURCHASE_ORDER,
                                purchaseOrderId,
                                userId,
                                Map.of(
                                                "processingInstructionRequest",
                                                processingInstructionRequest));

                workflowEngine.executeBusinessTransition(BusinessTypes.PURCHASE_ORDER, purchaseOrderId,
                                WorkflowEvents.APPROVE_ORDER, context);

                return toResponse(purchaseOrder);
        }

        private PurchaseOrderResponse toResponse(
                        PurchaseOrder entity) {
                List<PurchaseOrderResponse.Detail> details = entity.getDetails()
                                .stream()
                                .map(detail -> new PurchaseOrderResponse.Detail(
                                                detail.getId(),
                                                detail.getLineNo(),
                                                detail.getProduct().getId(),
                                                detail.getProduct().getCode(),
                                                detail.getProduct().getName(),
                                                detail.getOrderedQuantity(),
                                                detail.getUnitCode(),
                                                detail.getUnitPrice(),
                                                detail.getRequestedDeliveryDate(),
                                                detail.getRemarks()))
                                .toList();

                return new PurchaseOrderResponse(
                                entity.getId(),
                                entity.getPurchaseOrderNo(),
                                entity.getProject().getId(),
                                entity.getProject().getName(),
                                entity.getSupplier().getId(),
                                entity.getSupplier().getName(),
                                entity.getOrderDate(),
                                entity.getCurrencyCode(),
                                entity.getStatus().name(),
                                entity.getPaymentTermCode(),
                                entity.getDeliveryTermCode(),
                                entity.getRemarks(),
                                details);
        }

        @Transactional(readOnly = true)
        public Page<PurchaseOrderListResponse> findAll(Pageable pageable) {
                return purchaseOrderAuthorization.findAll(pageable);

        }

}
