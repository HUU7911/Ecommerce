package com.huumod.order.dto.response;

import com.huumod.contract.constant.OrderStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderStatusHistoryResponse {

    String id;
    OrderStatus oldStatus;
    OrderStatus newStatus;
    String changedBy;
    String note;
    Instant createdAt;
}