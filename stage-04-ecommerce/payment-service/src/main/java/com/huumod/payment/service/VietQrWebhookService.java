package com.huumod.payment.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huumod.order.service.OrderPaymentService;
import com.huumod.payment.configuration.VietQrProperties;
import com.huumod.payment.dto.response.VietQrTransactionWebhook;
import com.huumod.payment.entity.Payment;
import com.huumod.payment.entity.PaymentTransaction;
import com.huumod.payment.entity.WebhookEvent;
import com.huumod.payment.enums.PaymentProvider;
import com.huumod.payment.enums.PaymentStatus;
import com.huumod.payment.enums.TransactionStatus;
import com.huumod.payment.enums.WebhookProcessingStatus;
import com.huumod.payment.repository.PaymentRepository;
import com.huumod.payment.repository.PaymentTransactionRepository;
import com.huumod.payment.repository.WebhookEventRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VietQrWebhookService {

    VietQrProperties properties;
    PaymentRepository paymentRepository;
    PaymentTransactionRepository transactionRepository;
    WebhookEventRepository webhookEventRepository;
    OrderPaymentService orderPaymentService;
    ObjectMapper objectMapper;
    PaymentAmountReconciliation amountReconciliation;
    VietQrCallbackTokenService callbackTokenService;

    @Transactional
    public String process(String authorization, VietQrTransactionWebhook notification) {
        callbackTokenService.verifyBearer(authorization);

        if (notification == null
                || !StringUtils.hasText(notification.orderId())
                || !StringUtils.hasText(notification.amount()))
            throw new IllegalArgumentException("Invalid VietQR transaction notification");

        if (!"C".equalsIgnoreCase(notification.transType()))
            throw new IllegalArgumentException("Only incoming bank transfers are accepted");

        String transactionKey = StringUtils.hasText(notification.transactionId())
                ? notification.transactionId().trim()
                : notification.referenceNumber();
        if (!StringUtils.hasText(transactionKey))
            throw new IllegalArgumentException("VietQR transaction id or reference number is required");

        String eventId = transactionKey;
        var duplicateEvent = webhookEventRepository.findByProviderAndEventId(PaymentProvider.VIETQR, eventId);
        if (duplicateEvent.isPresent()) {
            return transactionRepository.findByProviderAndProviderTransactionId(
                    PaymentProvider.VIETQR.name(), transactionKey
            ).map(transaction -> transaction.getId().toString()).orElse(eventId);
        }

        var duplicateTransaction = transactionRepository.findByProviderAndProviderTransactionId(
                PaymentProvider.VIETQR.name(), transactionKey
        );
        if (duplicateTransaction.isPresent())
            return duplicateTransaction.get().getId().toString();

        Payment payment = paymentRepository.findByPaymentCode(notification.orderId().trim())
                .orElseThrow(() -> new IllegalArgumentException("No payment matches VietQR orderId"));

        if (StringUtils.hasText(properties.getBankAccount())
                && !properties.getBankAccount().equals(notification.bankAccount()))
            throw new IllegalArgumentException("Bank account does not match configured receiving account");

        BigDecimal receivedAmount;
        try {
            receivedAmount = new BigDecimal(notification.amount());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid transaction amount", exception);
        }

        if (receivedAmount.signum() <= 0)
            throw new IllegalArgumentException("Transaction amount must be positive");

        WebhookEvent event = new WebhookEvent();
        event.setProvider(PaymentProvider.VIETQR);
        event.setEventId(eventId);
        event.setEventType(notification.notificationType());
        event.setPayload(objectMapper.convertValue(notification, new TypeReference<Map<String, Object>>() {}));
        event.setProcessingStatus(WebhookProcessingStatus.PROCESSING);
        webhookEventRepository.saveAndFlush(event);

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setPayment(payment);
        transaction.setProvider(PaymentProvider.VIETQR.name());
        transaction.setProviderTransactionId(transactionKey);
        transaction.setBankReference(notification.referenceNumber());
        transaction.setBankAccount(notification.bankAccount());
        transaction.setAmount(receivedAmount);
        transaction.setTransferContent(notification.content());
        transaction.setTransactionTime(notification.transactionTime() == null
                ? Instant.now()
                : Instant.ofEpochMilli(notification.transactionTime()));
        transaction.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.saveAndFlush(transaction);

        BigDecimal totalReceived = transactionRepository.findByPaymentId(payment.getId())
                .stream()
                .filter(item -> item.getStatus() == TransactionStatus.SUCCESS)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        PaymentStatus paymentStatus = amountReconciliation.determineStatus(payment.getAmount(), totalReceived);

        if (orderPaymentService.isOrderCancelled(payment.getOrderId())) {
            payment.setStatus(PaymentStatus.REFUND_PENDING);
            orderPaymentService.updatePaymentStatus(
                    payment.getOrderId(),
                    com.huumod.contract.constant.PaymentStatus.REFUND_PENDING
            );
        } else if (paymentStatus == PaymentStatus.SUCCESS) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now());
            orderPaymentService.updatePaymentStatus(
                    payment.getOrderId(),
                    com.huumod.contract.constant.PaymentStatus.PAID
            );
        } else {
            payment.setStatus(paymentStatus);
            orderPaymentService.updatePaymentStatus(
                    payment.getOrderId(),
                    com.huumod.contract.constant.PaymentStatus.PENDING
            );
        }

        event.setProcessingStatus(WebhookProcessingStatus.PROCESSED);
        event.setProcessedAt(Instant.now());
        return transaction.getId().toString();
    }
}
