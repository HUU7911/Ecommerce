package com.huumod.cart.dto.response;

import com.huumod.ecommerce.cart.dto.response.CartItemResponse;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CartResponse {

    String id;
    Integer totalItems;
    Integer selectedItems;
    BigDecimal totalPrice;
    BigDecimal selectedTotalPrice;
    List<CartItemResponse> items;
}