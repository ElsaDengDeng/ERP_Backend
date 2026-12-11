package com.erp.online.processinginstruction.domain;

import com.erp.online.purchaseorder.domain.PurchaseOrder;
import com.erp.online.purchaseorder.domain.PurchaseOrderDetail;
import com.erp.online.purchaseorder.domain.PurchaseOrderStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Set;

@Service
public class ProcessingInstructionDomainService {

    public void validatePurchaseOrder(
        PurchaseOrder purchaseOrder
    ) {
        if (purchaseOrder.getStatus()
            != PurchaseOrderStatus.ORDER_APPROVED) {

            throw new IllegalStateException(
                "承認済の製品発注のみ加工指示を作成できます。"
            );
        }
    }

    public void validateDetail(
        PurchaseOrder purchaseOrder,
        PurchaseOrderDetail purchaseOrderDetail
    ) {
        boolean belongsToOrder =
            purchaseOrder.getDetails()
                .stream()
                .anyMatch(detail ->
                    detail.getId().equals(
                        purchaseOrderDetail.getId()
                    )
                );

        if (!belongsToOrder) {
            throw new IllegalArgumentException(
                "指定された発注明細は対象PurchaseOrderに属していません。"
            );
        }
    }

    public void validatePlannedPeriod(
        LocalDate start,
        LocalDate end
    ) {
        if (start != null
            && end != null
            && end.isBefore(start)) {

            throw new IllegalArgumentException(
                "加工完了予定日は開始予定日以降である必要があります。"
            );
        }
    }

    public void validateLineNo(
        Set<Integer> lineNos,
        Integer lineNo
    ) {
        if (!lineNos.add(lineNo)) {
            throw new IllegalArgumentException(
                "加工指示明細番号が重複しています: "
                    + lineNo
            );
        }
    }
}
