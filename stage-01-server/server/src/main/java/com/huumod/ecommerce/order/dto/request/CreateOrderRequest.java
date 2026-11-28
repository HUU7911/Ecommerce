package com.huumod.ecommerce.order.dto.request;

import com.huumod.ecommerce.contract.constant.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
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
public class CreateOrderRequest {

    @NotBlank
    @Size(max = 255)
    String recipientName;

    @NotBlank
    @Size(max = 30)
    String recipientPhone;

    @NotBlank
    @Size(max = 255)
    String province;

    @NotBlank
    @Size(max = 255)
    String district;

    @NotBlank
    @Size(max = 255)
    String ward;

    @NotBlank
    @Size(max = 1000)
    String addressLine;

    @Size(max = 2000)
    String note;

    @NotNull
    PaymentMethod paymentMethod;
}