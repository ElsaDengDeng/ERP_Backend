package com.erp.online.purchaseorder.domain;

import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PurchaseOrderDomainService {
    public void validateDetails(List<PurchaseOrderDetail> details) {
        if (details == null || details.isEmpty()) {
            throw new IllegalArgumentException("発注明細は1件以上必要です。");
        }

        Set<Integer> lineNumbers = new HashSet<>();

        for (PurchaseOrderDetail detail : details) {
            if (!lineNumbers.add(detail.getLineNo())) {
                throw new IllegalArgumentException("明細番号が重複しています: " + detail.getLineNo());
            }
        }
    }
}
