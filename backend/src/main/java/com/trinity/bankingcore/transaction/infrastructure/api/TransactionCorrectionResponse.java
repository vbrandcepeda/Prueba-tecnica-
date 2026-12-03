package com.trinity.bankingcore.transaction.infrastructure.api;

import com.trinity.bankingcore.transaction.domain.TransactionCorrection;
import java.util.UUID;

public record TransactionCorrectionResponse(
        UUID originalOperationId,
        String reason,
        TransactionResponse compensation,
        TransactionResponse replacement) {

    static TransactionCorrectionResponse from(TransactionCorrection correction) {
        return new TransactionCorrectionResponse(
                correction.originalOperationId(),
                correction.reason(),
                TransactionResponse.from(correction.compensation()),
                TransactionResponse.from(correction.replacement()));
    }
}
