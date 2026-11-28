package com.huumod.ecommerce.order.dto.request;

import com.huumod.ecommerce.contract.constant.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateOrderStatusRequest {

    @NotNull
    OrderStatus status;

    @Size(max = 2000)
    String note;
}