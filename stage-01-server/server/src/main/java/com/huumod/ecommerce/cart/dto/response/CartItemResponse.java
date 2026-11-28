package com.huumod.ecommerce.cart.dto.response;

import com.huumod.ecommerce.contract.constant.ProductType;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CartItemResponse {

    String id;
    ProductType productType;
    String productId;
    String productName;
    String productImage;
    String optionType;
    String optionColor;
    BigDecimal unitPrice;
    Integer quantity;
    Boolean selected;
    BigDecimal totalPrice;
}