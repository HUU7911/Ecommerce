package com.huumod.ecommerce.order.dto.response;

import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.contract.constant.PaymentMethod;
import com.huumod.ecommerce.contract.constant.PaymentStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderResponse {

    String id;
    String orderCode;
    String userId;

    OrderStatus status;
    PaymentStatus paymentStatus;
    PaymentMethod paymentMethod;

    List<OrderItemResponse> items;

    BigDecimal subtotal;
    BigDecimal shippingFee;
    BigDecimal discountAmount;
    BigDecimal totalAmount;

    String recipientName;
    String recipientPhone;

    String province;
    String district;
    String ward;
    String addressLine;

    String note;
    String cancelReason;

    List<OrderStatusHistoryResponse> history;

    Instant createdAt;
    Instant updatedAt;
}