package com.erp.online.estimateSampleRequest.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequest;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.shared.BusinessTypes;
import com.erp.online.shared.exception.ApiBusinessException;
import com.erp.online.workflow.application.WorkflowEngine;
import com.erp.online.workflow.repository.WorkflowInstanceRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

/** Explicit maintenance operation; runtime GET requests never create instances. */
@Service
public class SampleRequestWorkflowRecoveryService {
    private final EntityManager entityManager;
    private final WorkflowInstanceRepository instances;
    private final PurchaseOrderRepository orders;
    private final WorkflowEngine engine;

    public SampleRequestWorkflowRecoveryService(EntityManager entityManager,
            WorkflowInstanceRepository instances, PurchaseOrderRepository orders, WorkflowEngine engine) {
        this.entityManager = entityManager;
        this.instances = instances;
        this.orders = orders;
        this.engine = engine;
    }

    @Transactional
    public boolean recover(Long sampleRequestId) {
        if (sampleRequestId == null || sampleRequestId <= 0) {
            throw new IllegalArgumentException("正の見積依頼書IDが必要です。");
        }
        var source = entityManager.find(EstimateSampleRequest.class, sampleRequestId,
                LockModeType.PESSIMISTIC_WRITE);
        if (source == null) throw ApiBusinessException.notFound("見積依頼書が存在しません。");

        if (instances.findByBusinessTypeAndBusinessId(BusinessTypes.SAMPLE_REQUEST, sampleRequestId).isPresent()) {
            return false;
        }
        if ("CANCELLED".equals(source.getStatusCode()) || source.getDetails().isEmpty()) {
            throw ApiBusinessException.conflict("取消済みまたは明細のない依頼書はWorkflowを補完できません。");
        }
        if (orders.countDetailsBySampleRequestId(sampleRequestId) > 0) {
            throw ApiBusinessException.conflict("発注作成済みの依頼書は初期Workflowを補完できません。");
        }
        engine.startWorkflow(BusinessTypes.SAMPLE_REQUEST, sampleRequestId);
        return true;
    }
}
