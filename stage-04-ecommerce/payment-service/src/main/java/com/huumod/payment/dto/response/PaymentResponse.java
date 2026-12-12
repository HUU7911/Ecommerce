package com.huumod.payment.dto.response;

import com.huumod.payment.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        String id,
        String orderId,
        String paymentCode,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String bankCode,
        String bankAccount,
        String accountName,
        String qrContent,
        String qrImage,
        Instant expiresAt,
        Instant paidAt
) {
}
