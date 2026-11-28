package com.huumod.ecommerce.cart.mapper;

import com.huumod.ecommerce.cart.entity.Cart;
import com.huumod.ecommerce.cart.entity.CartItem;
import com.huumod.ecommerce.cart.dto.response.CartItemResponse;
import com.huumod.ecommerce.cart.dto.response.CartResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CartMapper {

    public CartResponse toCartResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(this::toCartItemResponse)
                .toList();

        BigDecimal totalPrice = items.stream()
                .map(CartItemResponse::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal selectedTotalPrice = cart.getItems().stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()))
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .id(cart.getId())
                .totalItems(cart.getItems().stream()
                        .mapToInt(CartItem::getQuantity)
                        .sum())
                .selectedItems(cart.getItems().stream()
                        .filter(item -> Boolean.TRUE.equals(item.getSelected()))
                        .mapToInt(CartItem::getQuantity)
                        .sum())
                .totalPrice(totalPrice)
                .selectedTotalPrice(selectedTotalPrice)
                .items(items)
                .build();
    }

    public CartItemResponse toCartItemResponse(CartItem item) {
        return CartItemResponse.builder()
                .id(item.getId())
                .productType(item.getProductType())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .productImage(item.getProductImage())
                .optionType(item.getOptionType())
                .optionColor(item.getOptionColor())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .selected(item.getSelected())
                .totalPrice(item.getTotalPrice())
                .build();
    }
}