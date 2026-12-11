package com.erp.online.purchaseorder.application;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequest;
import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequestDetail;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderFromSampleRequest;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderRequest;
import com.erp.online.purchaseorder.application.dto.PurchaseOrderResponse;
import com.erp.online.purchaseorder.repository.PurchaseOrderRepository;
import com.erp.online.shared.exception.ApiBusinessException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Service
@Validated
public class PurchaseOrderFromSampleRequestService {
    private final EntityManager entityManager;
    private final PurchaseOrderRepository repository;
    private final ObjectProvider<PurchaseOrderService> orderServiceProvider;

    public PurchaseOrderFromSampleRequestService(EntityManager entityManager,
            PurchaseOrderRepository purchaseOrderRepository,
            ObjectProvider<PurchaseOrderService> orderServiceProvider) {
        this.entityManager = entityManager;
        this.repository = purchaseOrderRepository;
        this.orderServiceProvider = orderServiceProvider;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long createForSampleRequest(Long sampleRequestId, @NotNull @Valid PurchaseOrderFromSampleRequest request,
            String userId) {
        if (!sampleRequestId.equals(request.sampleRequestId())) {
            throw new IllegalArgumentException("Workflow対象の見積依頼と発注元の見積依頼が一致しません。");
        }
        EstimateSampleRequest source = entityManager.find(EstimateSampleRequest.class, sampleRequestId,
                LockModeType.PESSIMISTIC_WRITE);
        if (source == null) {
            throw ApiBusinessException.notFound("見積・サンプル依頼書が存在しません。");
        }
        return createForProject(source.getProject().getId(), request, userId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long createForProject(Long projectId, @NotNull @Valid PurchaseOrderFromSampleRequest request,
            String userId) {
        EstimateSampleRequest source = entityManager.find(EstimateSampleRequest.class, request.sampleRequestId(),
                LockModeType.PESSIMISTIC_WRITE);

        if (source == null) {
            throw ApiBusinessException.notFound("見積・サンプル依頼書が存在しません。");
        }

        if (!source.getProject().getId().equals(projectId)) {
            throw new IllegalArgumentException("依頼書の案件とWorkflowの案件が一致しません。");
        }

        if ("CANCELLED".equals(source.getStatusCode())) {
            throw ApiBusinessException.conflict("この依頼書から製品発注書は作成済みです。");
        }

        if (repository.countDetailsBySampleRequestId(source.getId()) > 0) {
            throw ApiBusinessException.conflict("この依頼書から製品発注書は作成済みです。");
        }

        if (repository.existsByPurchaseOrderNo(request.purchaseOrderNo())) {
            throw ApiBusinessException.conflict("製品発注番号は既に存在します。");
        }

        Map<Long, EstimateSampleRequestDetail> sourceDetails = source.getDetails().stream()
                .collect(Collectors.toMap(EstimateSampleRequestDetail::getId, Function.identity()));

        var orderDetails = new ArrayList<PurchaseOrderRequest.Detail>();
        var usedLineNo = new HashSet<Integer>();
        var usedSourceIds = new HashSet<Long>();

        Map<Integer, EstimateSampleRequestDetail> sourcesByLine = new HashMap<>();

        for (var row : request.details()) {
            if (!usedLineNo.add(row.lineNo())) {
                throw new IllegalArgumentException("発注明細の行番号が重複しています。");
            }

            if (!usedSourceIds.add(row.sampleRequestDetailId())) {
                throw new IllegalArgumentException("同じ依頼明細が複数回指定されています。");
            }

            EstimateSampleRequestDetail sourceDetail = sourceDetails.get(row.sampleRequestDetailId());

            if (sourceDetail == null) {
                throw new IllegalArgumentException("指定明細は対象の依頼書に属していません。");
            }

            orderDetails.add(new PurchaseOrderRequest.Detail(row.lineNo(), sourceDetail.getProduct().getId(),
                    row.orderedQuantity(), sourceDetail.getUnitCode(), row.unitPrice(), row.requestedDeliveryDate(),
                    row.remarks()));

            sourcesByLine.put(row.lineNo(), sourceDetail);
        }

        PurchaseOrderRequest orderRequest = new PurchaseOrderRequest(request.purchaseOrderNo(),
                source.getProject().getId(), source.getSupplier().getId(), request.orderDate(), request.currencyCode(),
                request.paymentTermCode(), request.deliveryTermCode(), request.remarks(), orderDetails);

        // 既存処理で発注書保存と発注書単位Workflow開始を行う。
        PurchaseOrderResponse created = orderServiceProvider.getObject().create(orderRequest, userId);

        var saved = repository.findWithDetailsById(created.purchaseOrderId())
                .orElseThrow(() -> new IllegalStateException("作成した製品発注書を取得できません。"));

        for (var detail : saved.getDetails()) {
            EstimateSampleRequestDetail original = sourcesByLine.get(detail.getLineNo());

            if (original == null) {
                throw new IllegalArgumentException("発注明細と元依頼明細の対応が不正です。");
            }

            detail.linkSampleRequestDetail(original);
        }

        // 管理中Entityの変更をDBへ反映する。
        return saved.getId();

    }

}
