package com.huumod.payment.service;

import com.huumod.order.service.OrderPaymentService;
import com.huumod.payment.entity.Payment;
import com.huumod.payment.enums.PaymentStatus;
import com.huumod.payment.repository.PaymentRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentExpirationService {

    PaymentRepository paymentRepository;
    OrderPaymentService orderPaymentService;

    @Transactional
    public int expirePendingPayments() {
        var expiredPayments = paymentRepository
                .findAllByStatusAndExpiresAtBefore(PaymentStatus.PENDING, Instant.now());

        for (Payment payment : expiredPayments) {
            payment.setStatus(PaymentStatus.EXPIRED);
            orderPaymentService.expireUnpaidOrder(payment.getOrderId());
        }

        return expiredPayments.size();
    }
}
