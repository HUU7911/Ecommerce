
package com.huumod.ecommerce.cart.mapper;

import com.huumod.ecommerce.cart.dto.response.CartItemResponse;
import com.huumod.ecommerce.cart.dto.response.CartResponse;
import com.huumod.ecommerce.cart.entity.Cart;
import com.huumod.ecommerce.cart.entity.CartItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface CartMapper {

    @Mapping(target = "totalItems", expression = "java(calculateTotalItems(cart))")
    @Mapping(target = "selectedItems", expression = "java(calculateSelectedItems(cart))")
    @Mapping(target = "totalPrice", expression = "java(calculateTotalPrice(cart))")
    @Mapping(target = "selectedTotalPrice", expression = "java(calculateSelectedTotalPrice(cart))")
    CartResponse toCartResponse(Cart cart);

    CartItemResponse toCartItemResponse(CartItem item);

    @Named("calculateTotalItems")
    default int calculateTotalItems(Cart cart) {
        return cart.getItems().stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    @Named("calculateSelectedItems")
    default int calculateSelectedItems(Cart cart) {
        return cart.getItems().stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()))
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    @Named("calculateTotalPrice")
    default BigDecimal calculateTotalPrice(Cart cart) {
        return cart.getItems().stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Named("calculateSelectedTotalPrice")
    default BigDecimal calculateSelectedTotalPrice(Cart cart) {
        return cart.getItems().stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()))
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}