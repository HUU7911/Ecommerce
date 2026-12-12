package com.huumod.payment.service;

import com.huumod.payment.enums.PaymentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PaymentAmountReconciliation {

    public PaymentStatus determineStatus(BigDecimal expected, BigDecimal received) {
        if (expected == null || received == null || expected.signum() <= 0 || received.signum() <= 0)
            throw new IllegalArgumentException("Payment amounts must be positive");

        int comparison = received.compareTo(expected);
        if (comparison == 0) return PaymentStatus.SUCCESS;
        if (comparison < 0) return PaymentStatus.PARTIALLY_PAID;
        return PaymentStatus.OVERPAID;
    }
}
