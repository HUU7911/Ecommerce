package com.huumod.payment.dto.response;

public record VietQrGenerateResponse(
        String bankCode,
        String bankName,
        String bankAccount,
        String userBankName,
        String amount,
        String content,
        String qrCode,
        String imgId,
        String transactionId,
        String transactionRefId,
        String qrLink,
        String orderId,
        String vaAccount,
        String status,
        String message
) {
}
