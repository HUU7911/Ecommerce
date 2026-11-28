package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.contract.constant.PaymentMethod;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.order.entity.Order;
import com.huumod.ecommerce.order.entity.OrderStatusHistory;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Map;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderStatusService {

    OrderInventoryService inventoryService;

    private static final Map<OrderStatus, EnumSet<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.PENDING,
            EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),

            OrderStatus.CONFIRMED,
            EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),

            OrderStatus.PROCESSING,
            EnumSet.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED),

            OrderStatus.SHIPPING,
            EnumSet.of(OrderStatus.DELIVERED),

            OrderStatus.DELIVERED,
            EnumSet.of(OrderStatus.RETURNED),

            OrderStatus.CANCELLED,
            EnumSet.noneOf(OrderStatus.class),

            OrderStatus.RETURNED,
            EnumSet.noneOf(OrderStatus.class)
    );

    @Transactional
    public void changeStatus(
            Order order,
            OrderStatus newStatus,
            String changedBy,
            String note
    ) {

        OrderStatus oldStatus = order.getStatus();

        validateTransition(oldStatus, newStatus);

        if (newStatus == OrderStatus.SHIPPING) {
            inventoryService.consumeStock(order.getId());
        }

        if (newStatus == OrderStatus.CANCELLED) {
            inventoryService.releaseStock(order.getId());
        }

        order.setStatus(newStatus);

        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .changedBy(changedBy)
                .note(note)
                .build();

        order.addStatusHistory(history);
    }

    public void validateTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus
    ) {

        if (currentStatus == null || newStatus == null)
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);

        EnumSet<OrderStatus> allowed = TRANSITIONS.get(currentStatus);

        if (allowed == null || !allowed.contains(newStatus))
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);
    }

    public void validateCancellation(Order order) {

        if (order.getStatus() == OrderStatus.CANCELLED)
            throw new AppException(ErrorCode.ORDER_ALREADY_CANCELLED);

        if (order.getStatus() == OrderStatus.SHIPPING
                || order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.RETURNED)
            throw new AppException(ErrorCode.ORDER_INVALID_STATUS);
    }

    public void validatePaymentMethod(PaymentMethod paymentMethod) {

        if (paymentMethod != PaymentMethod.COD)
            throw new AppException(ErrorCode.ORDER_INVALID_PAYMENT_METHOD);
    }
}