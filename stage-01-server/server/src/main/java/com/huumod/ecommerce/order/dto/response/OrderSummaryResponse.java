package com.huumod.ecommerce.order.dto.response;

import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.contract.constant.PaymentStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderSummaryResponse {

    String id;
    String orderCode;

    OrderStatus status;
    PaymentStatus paymentStatus;

    BigDecimal totalAmount;

    Integer itemCount;

    Instant createdAt;
}