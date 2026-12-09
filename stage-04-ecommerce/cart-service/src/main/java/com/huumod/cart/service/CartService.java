package com.huumod.cart.service;

import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.SelectCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.huumod.ecommerce.cart.dto.response.CartResponse;
import com.huumod.ecommerce.cart.entity.Cart;
import com.huumod.ecommerce.cart.entity.CartItem;
import com.huumod.ecommerce.cart.mapper.CartMapper;
import com.huumod.ecommerce.cart.repository.CartItemRepository;
import com.huumod.ecommerce.cart.repository.CartRepository;
import com.huumod.ecommerce.cart.service.CartProductResolver;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CartService {

    CartRepository cartRepository;
    CartItemRepository cartItemRepository;
    CartMapper cartMapper;
    CartProductResolver productResolver;

    @Transactional
    public CartResponse addItem(AddCartItemRequest request) {
        String userId = getCurrentUserId();

        var product = productResolver.resolve(request);
        Cart cart = getOrCreateCart(userId);

        CartItem existingItem = cart.getItems().stream()
                .filter(item -> item.getProductType() == request.getProductType()
                        && item.getProductId().equals(request.getProductId())
                        && item.getOptionKey().equals(product.getOptionKey()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            int newQuantity = existingItem.getQuantity() + request.getQuantity();
            productResolver.validateStock(request.getProductType(), request.getProductId(), newQuantity);
            existingItem.setQuantity(newQuantity);
            existingItem.setUnitPrice(product.getUnitPrice());
            existingItem.setProductName(product.getProductName());
            existingItem.setProductImage(product.getProductImage());
        } else {
            CartItem item = CartItem.builder()
                    .productType(product.getProductType())
                    .productId(product.getProductId())
                    .optionKey(product.getOptionKey())
                    .optionType(product.getOptionType())
                    .optionColor(product.getOptionColor())
                    .productName(product.getProductName())
                    .productImage(product.getProductImage())
                    .unitPrice(product.getUnitPrice())
                    .quantity(request.getQuantity())
                    .selected(true)
                    .build();

            cart.addItem(item);
        }

        return cartMapper.toCartResponse(cartRepository.save(cart));
    }

    @Transactional(readOnly = true)
    public CartResponse getCart() {
        String userId = getCurrentUserId();

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> Cart.builder()
                        .items(new ArrayList<>())
                        .build());

        return cartMapper.toCartResponse(cart);
    }

    @Transactional
    public CartResponse updateQuantity(String itemId, UpdateCartItemRequest request) {
        Cart cart = getCurrentCartForUpdate();

        CartItem item = findCartItem(cart, itemId);
        productResolver.validateStock(item.getProductType(), item.getProductId(), request.getQuantity());

        item.setQuantity(request.getQuantity());

        return cartMapper.toCartResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateSelection(String itemId, SelectCartItemRequest request) {
        Cart cart = getCurrentCartForUpdate();

        CartItem item = findCartItem(cart, itemId);
        item.setSelected(request.getSelected());

        return cartMapper.toCartResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeItem(String itemId) {
        Cart cart = getCurrentCartForUpdate();

        CartItem item = findCartItem(cart, itemId);
        cart.removeItem(item);

        return cartMapper.toCartResponse(cartRepository.save(cart));
    }

    @Transactional
    public void clearCart() {
        Cart cart = getCurrentCartForUpdate();
        cart.clearItems();
        cartRepository.save(cart);
    }

    private Cart getOrCreateCart(String userId) {
        return cartRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> cartRepository.save(Cart.builder()
                        .userId(userId)
                        .items(new ArrayList<>())
                        .build()));
    }

    private Cart getCurrentCartForUpdate() {
        String userId = getCurrentUserId();

        return cartRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CART_NOT_FOUND));
    }

    private CartItem findCartItem(Cart cart, String itemId) {
        return cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new AppException(ErrorCode.CART_ITEM_NOT_FOUND));
    }

    private String getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated())
            throw new AppException(ErrorCode.UNAUTHENTICATED);

        return authentication.getName();
    }
}