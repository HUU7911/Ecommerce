package com.huumod.ecommerce.order.dto.response;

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
public class OrderItemResponse {

    String id;

    ProductType productType;
    String productId;

    String productName;
    String productImage;

    String optionKey;
    String optionType;
    String optionColor;

    BigDecimal unitPrice;
    Integer quantity;
    BigDecimal totalPrice;
}