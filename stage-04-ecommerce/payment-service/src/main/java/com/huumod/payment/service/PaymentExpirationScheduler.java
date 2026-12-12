package com.huumod.payment.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentExpirationScheduler {

    PaymentExpirationService expirationService;

    @Scheduled(fixedDelayString = "${payment.vietqr.expiration-scan-ms:30000}")
    public void expirePayments() {
        int count = expirationService.expirePendingPayments();
        if (count > 0)
            log.info("Expired {} pending VietQR payment(s)", count);
    }
}
