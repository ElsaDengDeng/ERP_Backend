package com.erp.online.deliveryschedule.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.erp.online.processinginstruction.domain.ProcessingInstruction;
import com.erp.online.processinginstruction.domain.ProcessingInstructionDetail;
import com.erp.online.processinginstruction.domain.ProcessingInstructionStatus;

@Service
public class DeliveryScheduleDomainService {

    public void validateSource(ProcessingInstruction instruction) {
        if (instruction == null || instruction.getId() == null) {
            throw new IllegalArgumentException("作成元の加工指示書が存在しません。");
        }

        if (instruction.getStatus() == ProcessingInstructionStatus.CANCELLED) {
            throw new IllegalStateException("取消済の加工指示書から納品予定を作成できません。");
        }
    }

    private void validateQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("納品予定数量は0より大きい値で指定してください。");
        }

        try {
            BigDecimal normalized = quantity.setScale(4, RoundingMode.UNNECESSARY);

            if (normalized.precision() > 18) {
                throw new IllegalArgumentException("納品予定数量は整数14桁・小数4桁以内で指定してください。");
            }
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("納品予定数量は小数4桁以内で指定してください。", exception);
        }
    }

    public void validateDetail(ProcessingInstruction processingInstruction,
            ProcessingInstructionDetail instructionDetail) {
        if (processingInstruction == null || processingInstruction.getId() == null) {
            throw new IllegalArgumentException("作成元の加工指示書が存在しません。");
        }

        if (instructionDetail == null || instructionDetail.getId() == null) {
            throw new IllegalArgumentException("作成元の加工指示明細が存在しません。");
        }

        boolean belongsToInstruction = processingInstruction.getDetails().stream()
                .anyMatch(detail -> instructionDetail.getId().equals(detail.getId()));

        if (!belongsToInstruction) {
            throw new IllegalArgumentException("指定された加工指示明細は対象の加工指示書に属していません: " + instructionDetail.getId());
        }
    }
}
