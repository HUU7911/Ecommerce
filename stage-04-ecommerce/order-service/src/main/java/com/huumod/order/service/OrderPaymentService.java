package com.huumod.order.service;

import com.huumod.contract.constant.PaymentStatus;
import com.huumod.contract.exception.AppException;
import com.huumod.contract.exception.ErrorCode;
import com.huumod.order.entity.Order;
import com.huumod.order.repository.OrderRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderPaymentService {

    OrderRepository orderRepository;
    OrderStatusService orderStatusService;

    @Transactional
    public void updatePaymentStatus(String orderId, PaymentStatus paymentStatus) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (order.getPaymentStatus() == PaymentStatus.PAID
                && paymentStatus != PaymentStatus.REFUNDED
                && paymentStatus != PaymentStatus.REFUND_PENDING)
            return;

        order.setPaymentStatus(paymentStatus);
        orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public boolean isOrderCancelled(String orderId) {
        return orderRepository.findById(orderId)
                .map(order -> order.getStatus() == com.huumod.contract.constant.OrderStatus.CANCELLED)
                .orElse(false);
    }

    @Transactional
    public void expireUnpaidOrder(String orderId) {
        cancelUnpaidOrder(orderId, "Payment expired");
    }

    @Transactional
    public void cancelUnpaidOrder(String orderId, String reason) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElse(null);
        if (order == null
                || order.getStatus() != com.huumod.contract.constant.OrderStatus.PENDING
                || order.getPaymentStatus() == PaymentStatus.PAID)
            return;

        order.setPaymentStatus(PaymentStatus.UNPAID);
        orderStatusService.changeStatus(
                order,
                com.huumod.contract.constant.OrderStatus.CANCELLED,
                "SYSTEM",
                reason
        );
        orderRepository.save(order);
    }
}
