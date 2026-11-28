package com.huumod.ecommerce.cart.controller;

import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.SelectCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.huumod.ecommerce.cart.dto.response.CartResponse;
import com.huumod.ecommerce.cart.service.CartService;
import com.huumod.ecommerce.contract.ApiResponse;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CartController {

    CartService cartService;

    @GetMapping
    public ApiResponse<CartResponse> getCart() {
        return ApiResponse.<CartResponse>builder()
                .results(cartService.getCart())
                .build();
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.<CartResponse>builder()
                .message("Add product to cart successfully")
                .results(cartService.addItem(request))
                .build();
    }

    @PatchMapping("/items/{itemId}")
    public ApiResponse<CartResponse> updateQuantity(
            @PathVariable String itemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return ApiResponse.<CartResponse>builder()
                .message("Update cart item successfully")
                .results(cartService.updateQuantity(itemId, request))
                .build();
    }

    @PatchMapping("/items/{itemId}/selection")
    public ApiResponse<CartResponse> updateSelection(
            @PathVariable String itemId,
            @Valid @RequestBody SelectCartItemRequest request) {
        return ApiResponse.<CartResponse>builder()
                .message("Update cart item selection successfully")
                .results(cartService.updateSelection(itemId, request))
                .build();
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeItem(@PathVariable String itemId) {
        return ApiResponse.<CartResponse>builder()
                .message("Remove cart item successfully")
                .results(cartService.removeItem(itemId))
                .build();
    }

    @DeleteMapping
    public ApiResponse<Void> clearCart() {
        cartService.clearCart();

        return ApiResponse.<Void>builder()
                .message("Clear cart successfully")
                .build();
    }
}