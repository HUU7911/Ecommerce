package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.order.entity.OrderItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class OrderCalculationService {

    @Value("${app.order.shipping-fee:30000}")
    BigDecimal defaultShippingFee;

    public BigDecimal calculateItemTotal(BigDecimal unitPrice, Integer quantity) {
        if (unitPrice == null || unitPrice.signum() < 0 || quantity == null || quantity <= 0)
            throw new AppException(ErrorCode.ORDER_INVALID_AMOUNT);

        return unitPrice.multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateSubtotal(List<OrderItem> items) {
        if (items == null || items.isEmpty())
            throw new AppException(ErrorCode.ORDER_EMPTY_CART);

        return items.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateShippingFee(BigDecimal subtotal) {
        if (subtotal == null || subtotal.signum() < 0)
            throw new AppException(ErrorCode.ORDER_INVALID_AMOUNT);

        return defaultShippingFee;
    }

    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateTotal(
            BigDecimal subtotal,
            BigDecimal shippingFee,
            BigDecimal discountAmount
    ) {
        if (subtotal == null || shippingFee == null || discountAmount == null)
            throw new AppException(ErrorCode.ORDER_INVALID_AMOUNT);

        if (subtotal.signum() < 0
                || shippingFee.signum() < 0
                || discountAmount.signum() < 0
                || discountAmount.compareTo(subtotal) > 0)
            throw new AppException(ErrorCode.ORDER_INVALID_AMOUNT);

        return subtotal.add(shippingFee)
                .subtract(discountAmount)
                .setScale(2, RoundingMode.HALF_UP);
    }
}