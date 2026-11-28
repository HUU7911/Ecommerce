package com.huumod.ecommerce.cart.dto.request;

import com.huumod.ecommerce.contract.constant.ProductType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AddCartItemRequest {

    @NotNull
    ProductType productType;

    @NotBlank
    String productId;

    @NotBlank
    String optionType;

    String optionColor;

    @NotNull
    @Min(1)
    Integer quantity;
}