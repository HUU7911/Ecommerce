package com.huumod.payment.repository;

import com.huumod.payment.entity.Payment;
import com.huumod.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByPaymentCode(String paymentCode);

    List<Payment> findByOrderId(String orderId);

    Optional<Payment> findFirstByOrderIdAndStatusOrderByCreatedAtDesc(String orderId, PaymentStatus status);

    List<Payment> findAllByStatusAndExpiresAtBefore(PaymentStatus status, java.time.Instant expiresAt);

    boolean existsByPaymentCode(String paymentCode);
}
