package com.erp.online.estimateSampleRequest.application;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.erp.online.estimateSampleRequest.application.dto.EstimateSampleRequestRequest;
import com.erp.online.estimateSampleRequest.application.dto.EstimateSampleRequestResponse;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequest;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequestDetail;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequestDomainService;
import com.erp.online.estimateSampleRequest.repository.EstimateSampleRequestRepository;
import com.erp.online.master.domain.Product;
import com.erp.online.master.domain.Project;
import com.erp.online.master.domain.Supplier;
import com.erp.online.shared.BusinessTypes;
import com.erp.online.shared.exception.ApiBusinessException;
import com.erp.online.workflow.application.WorkflowEngine;

import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Service
@Validated
public class EstimateSampleRequestService {
    private final EstimateSampleRequestRepository repository;
    private final EstimateSampleRequestDomainService domainService;
    private final EntityManager entityManager;
    private final ObjectProvider<WorkflowEngine> workflowEngineProvider;

    public EstimateSampleRequestService(EstimateSampleRequestRepository repository,
            EstimateSampleRequestDomainService domainService, EntityManager entityManager,
            ObjectProvider<WorkflowEngine> workflowEngineProvider) {
        this.repository = repository;
        this.domainService = domainService;
        this.entityManager = entityManager;
        this.workflowEngineProvider = workflowEngineProvider;
    }

    @Transactional
    public EstimateSampleRequestResponse create(@NotNull @Valid EstimateSampleRequestRequest request, String userId) {
        domainService.validate(request.requestDate(), request.dueDate(),
                request.details().stream().map(EstimateSampleRequestRequest.Detail::lineNo).toList());

        if (repository.existsByRequestNo(request.requestNo())) {
            throw ApiBusinessException.conflict("依頼番号は既に存在します。");
        }

        Project project = requireMaster(Project.class, request.projectId(), "案件");

        Supplier supplier = requireMaster(Supplier.class, request.supplierId(), "仕入先");

        EstimateSampleRequest entity = new EstimateSampleRequest(request.requestNo(), project, supplier,
                request.requestDate(), request.dueDate(), request.typeCode(), "DRAFT", request.remarks(), userId);

        for (EstimateSampleRequestRequest.Detail row : request.details()) {
            Product product = requireMaster(Product.class, row.productId(), "製品");

            entity.addDetail(new EstimateSampleRequestDetail(row.lineNo(), product, row.requestQuantity(),
                    row.sampleQuantity(), row.unitCode(), row.targetUnitPrice(), row.specification(), userId));
        }
        // // 見積依頼と明細を保存し、見積依頼IDを確定する。
        EstimateSampleRequest saved = repository.saveAndFlush(entity);

        // 作成した見積依頼専用のWorkflowInstanceを登録する。
        workflowEngineProvider.getObject().startWorkflow(BusinessTypes.SAMPLE_REQUEST, saved.getId());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public EstimateSampleRequestResponse findById(Long id) {
        EstimateSampleRequest entity = repository.findWithDetailsById(id)
                .orElseThrow(() -> ApiBusinessException.notFound("サンプル依頼書が存在しません: " + id));

        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public Page<EstimateSampleRequestResponse.ListItem> findAll(Pageable pageable) {
        return repository.findAll(pageable)
                .map(entity -> new EstimateSampleRequestResponse.ListItem(entity.getId(), entity.getRequestNo(),
                        entity.getProject().getName(), entity.getSupplier().getName(), entity.getRequestDate(),
                        entity.getDueDate(), entity.getStatusCode()));
    }

    private <T> T requireMaster(Class<T> entityType, Long id, String label) {
        T entity = entityManager.find(entityType, id);
        if (entity == null) {
            throw new IllegalArgumentException(label + "が存在しません: " + id);
        }
        return entity;
    }

    private EstimateSampleRequestResponse toResponse(EstimateSampleRequest entity) {
        var details = entity.getDetails().stream()
                .map(row -> new EstimateSampleRequestResponse.Detail(row.getId(), row.getLineNo(),
                        row.getProduct().getId(), row.getProduct().getCode(), row.getProduct().getName(),
                        row.getRequestQuantity(), row.getSampleQuantity(), row.getUnitCode(), row.getTargetUnitPrice(),
                        row.getSpecification()))
                .toList();

        return new EstimateSampleRequestResponse(entity.getId(), entity.getRequestNo(), entity.getProject().getId(),
                entity.getProject().getName(), entity.getSupplier().getId(), entity.getSupplier().getName(),
                entity.getRequestDate(), entity.getDueDate(), entity.getTypeCode(), entity.getStatusCode(),
                entity.getRemarks(), details);
    }
}
