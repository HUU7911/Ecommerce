package com.huumod.ecommerce.cart.entity;

import com.huumod.ecommerce.contract.constant.ProductType;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ResolvedCartProduct {
    ProductType productType;
    String productId;
    String productName;
    String productImage;
    String optionType;
    String optionColor;
    String optionKey;
    BigDecimal unitPrice;
}
