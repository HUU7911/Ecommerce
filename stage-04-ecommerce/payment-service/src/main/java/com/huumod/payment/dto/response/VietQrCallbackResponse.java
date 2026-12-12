package com.huumod.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VietQrCallbackResponse(
        boolean error,
        String errorReason,
        String toastMessage,
        Object object
) {
    public record TransactionObject(
            @JsonProperty("reftransactionid") String referenceTransactionId
    ) {
    }
}
