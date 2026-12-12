package com.huumod.payment.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VietQrGenerateRequest(
        String bankCode,
        String bankAccount,
        String userBankName,
        String content,
        int qrType,
        long amount,
        String orderId,
        String transType
) {
}
