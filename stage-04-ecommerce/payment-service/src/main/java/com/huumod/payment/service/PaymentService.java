package com.huumod.payment.service;

import com.huumod.contract.constant.PaymentMethod;
import com.huumod.contract.constant.OrderStatus;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.order.dto.response.OrderResponse;
import com.huumod.order.service.OrderPaymentService;
import com.huumod.order.service.OrderService;
import com.huumod.payment.configuration.VietQrProperties;
import com.huumod.payment.dto.response.PaymentResponse;
import com.huumod.payment.dto.request.VietQrGenerateRequest;
import com.huumod.payment.dto.response.VietQrGenerateResponse;
import com.huumod.payment.entity.Payment;
import com.huumod.payment.enums.PaymentMethodType;
import com.huumod.payment.enums.PaymentProvider;
import com.huumod.payment.enums.PaymentStatus;
import com.huumod.payment.repository.PaymentRepository;
import com.huumod.payment.provider.VietQrClient;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentService {

    PaymentRepository paymentRepository;
    OrderService orderService;
    OrderPaymentService orderPaymentService;
    VietQrClient vietQrClient;
    VietQrProperties properties;
    QrImageService qrImageService;

    @Transactional
    public PaymentResponse createVietQrPayment(String orderId) {
        OrderResponse order = orderService.getMyOrder(orderId);

        if (order.getPaymentMethod() != PaymentMethod.BANK_TRANSFER)
            throw new AppException(ErrorCode.ORDER_INVALID_PAYMENT_METHOD);

        if (order.getStatus() == OrderStatus.CANCELLED)
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);

        if (order.getPaymentStatus() == com.huumod.contract.constant.PaymentStatus.PAID) {
            var successful = paymentRepository
                    .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(orderId, PaymentStatus.SUCCESS);
            if (successful.isPresent())
                return toResponse(successful.get());
            throw new AppException(ErrorCode.PAYMENT_INVALID_STATUS);
        }

        var partiallyPaid = paymentRepository
                .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(orderId, PaymentStatus.PARTIALLY_PAID);
        if (partiallyPaid.isPresent())
            return toResponse(partiallyPaid.get());

        var overpaid = paymentRepository
                .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(orderId, PaymentStatus.OVERPAID);
        if (overpaid.isPresent())
            throw new AppException(ErrorCode.PAYMENT_INVALID_STATUS);

        var existing = paymentRepository
                .findFirstByOrderIdAndStatusOrderByCreatedAtDesc(orderId, PaymentStatus.PENDING);

        if (existing.isPresent() && existing.get().getExpiresAt() != null
                && existing.get().getExpiresAt().isAfter(Instant.now()))
            return toResponse(existing.get());

        existing.ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.EXPIRED);
                paymentRepository.saveAndFlush(payment);
            }
        });

        String paymentCode = generatePaymentCode();
        long amount = order.getTotalAmount().longValueExact();
        if (amount <= 0)
            throw new AppException(ErrorCode.PAYMENT_INVALID_AMOUNT);

        Instant expiresAt = Instant.now().plusSeconds(
                properties.getPaymentExpirationMinutes() * 60);

        VietQrGenerateRequest request = new VietQrGenerateRequest(
                properties.getBankCode(),
                properties.getBankAccount(),
                properties.getAccountName(),
                paymentCode,
                0,
                amount,
                paymentCode,
                "C"
        );

        VietQrGenerateResponse qr;
        try {
            qr = vietQrClient.generateQr(request);
        } catch (Exception exception) {
            throw new AppException(ErrorCode.PAYMENT_PROVIDER_UNAVAILABLE);
        }

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setPaymentCode(paymentCode);
        payment.setProvider(PaymentProvider.VIETQR);
        payment.setMethod(PaymentMethodType.BANK_TRANSFER);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("VND");
        payment.setStatus(PaymentStatus.PENDING);
        payment.setQrContent(qr.qrCode());
        payment.setQrUrl(qrImageService.toDataUri(qr.qrCode()));
        payment.setExpiresAt(expiresAt);

        paymentRepository.save(payment);
        orderPaymentService.updatePaymentStatus(
                orderId,
                com.huumod.contract.constant.PaymentStatus.PENDING
        );
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(String paymentCode) {
        Payment payment = paymentRepository.findByPaymentCode(paymentCode)
                .orElseThrow(() -> new AppException(ErrorCode.PAYMENT_NOT_FOUND));
        orderService.getMyOrder(payment.getOrderId());
        return toResponse(payment);
    }

    @Transactional
    public PaymentResponse cancelPayment(String paymentCode) {
        Payment payment = paymentRepository.findByPaymentCode(paymentCode)
                .orElseThrow(() -> new AppException(ErrorCode.PAYMENT_NOT_FOUND));
        orderService.getMyOrder(payment.getOrderId());

        if (payment.getStatus() != PaymentStatus.PENDING)
            throw new AppException(ErrorCode.PAYMENT_INVALID_STATUS);

        payment.setStatus(PaymentStatus.CANCELLED);
        orderPaymentService.cancelUnpaidOrder(payment.getOrderId(), "Payment cancelled by customer");

        return toResponse(payment);
    }

    private String generatePaymentCode() {
        return "OT" + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 11)
                .toUpperCase();
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId().toString(),
                payment.getOrderId(),
                payment.getPaymentCode(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                properties.getBankCode(),
                properties.getBankAccount(),
                properties.getAccountName(),
                payment.getQrContent(),
                payment.getQrUrl(),
                payment.getExpiresAt(),
                payment.getPaidAt()
        );
    }
}
