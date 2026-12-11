package com.erp.online.estimateSampleRequest.domain;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class EstimateSampleRequestDomainService {
    public void validate(LocalDate requestDate, LocalDate dueDate, List<Integer> lineNos) {
        if (requestDate == null) {
            throw new IllegalArgumentException("依頼日は必須です。");
        }

        if (dueDate != null && dueDate.isBefore(requestDate)) {
            throw new IllegalArgumentException("回答希望日は依頼日以降にしてください。");
        }

        if (lineNos == null || lineNos.isEmpty()) {
            throw new IllegalArgumentException("明細を1件以上登録してください。");
        }

        var usedLineNos = new HashSet<Integer>();

        for (Integer lineNo : lineNos) {
            if (lineNo == null || lineNo <= 0) {
                throw new IllegalArgumentException("行番号は1以上にしてください。");
            }

            if (!usedLineNos.add(lineNo)) {
                throw new IllegalArgumentException("行番号が重複しています: " + lineNo);
            }
        }
    }
}
