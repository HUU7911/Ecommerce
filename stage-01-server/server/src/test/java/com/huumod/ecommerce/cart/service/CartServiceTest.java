package com.huumod.ecommerce.cart.service;

import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.SelectCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.huumod.ecommerce.cart.dto.response.CartResponse;
import com.huumod.ecommerce.cart.entity.Cart;
import com.huumod.ecommerce.cart.entity.CartItem;
import com.huumod.ecommerce.cart.entity.ResolvedCartProduct;
import com.huumod.ecommerce.cart.mapper.CartMapper;
import com.huumod.ecommerce.cart.repository.CartItemRepository;
import com.huumod.ecommerce.cart.repository.CartRepository;
import com.huumod.ecommerce.contract.constant.ProductType;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    private static final String USER_ID = "user-001";
    private static final String CART_ID = "cart-001";
    private static final String ITEM_ID = "item-001";
    private static final String PRODUCT_ID = "product-001";
    private static final BigDecimal UNIT_PRICE = new BigDecimal("25000000");

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private CartProductResolver productResolver;

    private final CartMapper cartMapper = Mappers.getMapper(CartMapper.class);

    private CartService cartService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        USER_ID,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                )
        );

        lenient().when(cartRepository.save(any(Cart.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        cartService = new CartService(
                cartRepository,
                cartItemRepository,
                cartMapper,
                productResolver
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ==================== ADD ITEM ====================

    @Test
    void addItem_shouldAddNewItem() {
        Cart cart = createCart();
        AddCartItemRequest request = createAddRequest(2);
        ResolvedCartProduct product = createResolvedProduct();

        mockExistingCart(cart);
        when(productResolver.resolve(request)).thenReturn(product);

        CartResponse response = cartService.addItem(request);

        assertNotNull(response);
        assertEquals(CART_ID, response.getId());
        assertEquals(2, response.getTotalItems());
        assertEquals(2, response.getSelectedItems());
        assertEquals(new BigDecimal("50000000"), response.getTotalPrice());
        assertEquals(new BigDecimal("50000000"), response.getSelectedTotalPrice());
        assertEquals(1, response.getItems().size());

        CartItem item = cart.getItems().getFirst();

        assertEquals(ProductType.PHONE, item.getProductType());
        assertEquals(PRODUCT_ID, item.getProductId());
        assertEquals("PHONE:256GB:BLACK", item.getOptionKey());
        assertEquals("256GB", item.getOptionType());
        assertEquals("Black", item.getOptionColor());
        assertEquals("iPhone", item.getProductName());
        assertEquals("iphone.webp", item.getProductImage());
        assertEquals(UNIT_PRICE, item.getUnitPrice());
        assertEquals(2, item.getQuantity());
        assertTrue(item.getSelected());
        assertSame(cart, item.getCart());

        verify(productResolver).resolve(request);
        verify(productResolver, never()).validateStock(any(), any(), anyInt());
        verify(cartRepository).findByUserIdForUpdate(USER_ID);
        verify(cartRepository).save(cart);
    }

    @Test
    void addItem_shouldIncreaseQuantityWhenItemAlreadyExists() {
        Cart cart = createCart();
        CartItem existingItem = createCartItem(2);
        cart.addItem(existingItem);

        AddCartItemRequest request = createAddRequest(3);
        ResolvedCartProduct product = createResolvedProduct();

        mockExistingCart(cart);
        when(productResolver.resolve(request)).thenReturn(product);

        CartResponse response = cartService.addItem(request);

        assertNotNull(response);
        assertEquals(5, response.getTotalItems());
        assertEquals(5, response.getSelectedItems());
        assertEquals(new BigDecimal("125000000"), response.getTotalPrice());
        assertEquals(1, response.getItems().size());

        assertEquals(5, existingItem.getQuantity());
        assertEquals(UNIT_PRICE, existingItem.getUnitPrice());

        verify(productResolver).resolve(request);
        verify(productResolver).validateStock(ProductType.PHONE, PRODUCT_ID, 5);
        verify(cartRepository).save(cart);
    }

    @Test
    void addItem_shouldCreateCartWhenCartDoesNotExist() {
        AddCartItemRequest request = createAddRequest(1);
        ResolvedCartProduct product = createResolvedProduct();

        when(productResolver.resolve(request)).thenReturn(product);
        when(cartRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.empty());

        CartResponse response = cartService.addItem(request);

        assertNotNull(response);
        assertEquals(1, response.getTotalItems());
        assertEquals(1, response.getSelectedItems());
        assertEquals(UNIT_PRICE, response.getTotalPrice());
        assertEquals(1, response.getItems().size());

        verify(cartRepository).findByUserIdForUpdate(USER_ID);
        verify(cartRepository, times(2)).save(any(Cart.class));
    }

    @Test
    void addItem_shouldNotAddItemWhenProductCannotBeResolved() {
        AddCartItemRequest request = createAddRequest(1);

        when(productResolver.resolve(request))
                .thenThrow(new AppException(ErrorCode.CART_ITEM_NOT_FOUND));

        assertThrows(AppException.class, () -> cartService.addItem(request));

        verify(productResolver).resolve(request);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    // ==================== GET CART ====================

    @Test
    void getCart_shouldReturnCartWithItems() {
        Cart cart = createCart();
        cart.addItem(createCartItem(2));
        cart.addItem(createCartItem(1));

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

        CartResponse response = cartService.getCart();

        assertNotNull(response);
        assertEquals(CART_ID, response.getId());
        assertEquals(3, response.getTotalItems());
        assertEquals(3, response.getSelectedItems());
        assertEquals(new BigDecimal("75000000"), response.getTotalPrice());
        assertEquals(new BigDecimal("75000000"), response.getSelectedTotalPrice());
        assertEquals(2, response.getItems().size());

        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void getCart_shouldReturnEmptyCartWhenCartDoesNotExist() {
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        CartResponse response = cartService.getCart();

        assertNotNull(response);
        assertNull(response.getId());
        assertEquals(0, response.getTotalItems());
        assertEquals(0, response.getSelectedItems());
        assertEquals(BigDecimal.ZERO, response.getTotalPrice());
        assertEquals(BigDecimal.ZERO, response.getSelectedTotalPrice());
        assertNotNull(response.getItems());
        assertTrue(response.getItems().isEmpty());

        verify(cartRepository).findByUserId(USER_ID);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void getCart_shouldCalculateOnlySelectedItemsInSelectedTotal() {
        Cart cart = createCart();

        CartItem selectedItem = createCartItem(2);
        CartItem unselectedItem = createCartItem(3);
        unselectedItem.setSelected(false);

        cart.addItem(selectedItem);
        cart.addItem(unselectedItem);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

        CartResponse response = cartService.getCart();

        assertNotNull(response);
        assertEquals(5, response.getTotalItems());
        assertEquals(2, response.getSelectedItems());
        assertEquals(new BigDecimal("125000000"), response.getTotalPrice());
        assertEquals(new BigDecimal("50000000"), response.getSelectedTotalPrice());
    }

    @Test
    void getCart_shouldThrowWhenUserIsUnauthenticated() {
        SecurityContextHolder.clearContext();

        assertThrows(AppException.class, () -> cartService.getCart());

        verify(cartRepository, never()).findByUserId(any());
    }

    // ==================== UPDATE QUANTITY ====================

    @Test
    void updateQuantity_shouldUpdateItemQuantity() {
        Cart cart = createCart();
        CartItem item = createCartItem(2);
        cart.addItem(item);

        UpdateCartItemRequest request = new UpdateCartItemRequest();
        request.setQuantity(5);

        mockExistingCart(cart);
        when(cartItemRepository.findByIdAndCartId(ITEM_ID, CART_ID))
                .thenReturn(Optional.of(item));

        CartResponse response = cartService.updateQuantity(ITEM_ID, request);

        assertNotNull(response);
        assertEquals(5, item.getQuantity());
        assertEquals(5, response.getTotalItems());
        assertEquals(new BigDecimal("125000000"), response.getTotalPrice());

        verify(productResolver).validateStock(ProductType.PHONE, PRODUCT_ID, 5);
        verify(cartItemRepository).findByIdAndCartId(ITEM_ID, CART_ID);
        verify(cartRepository).save(cart);
    }

    @Test
    void updateQuantity_shouldThrowWhenItemDoesNotBelongToCart() {
        Cart cart = createCart();

        UpdateCartItemRequest request = new UpdateCartItemRequest();
        request.setQuantity(5);

        mockExistingCart(cart);
        when(cartItemRepository.findByIdAndCartId(ITEM_ID, CART_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                AppException.class,
                () -> cartService.updateQuantity(ITEM_ID, request)
        );

        verify(cartRepository, never()).save(any(Cart.class));
        verify(productResolver, never()).validateStock(any(), any(), anyInt());
    }

    // ==================== UPDATE SELECTION ====================

    @Test
    void updateSelection_shouldUpdateSelectedStatus() {
        Cart cart = createCart();
        CartItem item = createCartItem(2);
        cart.addItem(item);

        SelectCartItemRequest request = new SelectCartItemRequest();
        request.setSelected(false);

        mockExistingCart(cart);
        when(cartItemRepository.findByIdAndCartId(ITEM_ID, CART_ID))
                .thenReturn(Optional.of(item));

        CartResponse response = cartService.updateSelection(ITEM_ID, request);

        assertNotNull(response);
        assertFalse(item.getSelected());
        assertEquals(0, response.getSelectedItems());
        assertEquals(BigDecimal.ZERO, response.getSelectedTotalPrice());
        assertEquals(2, response.getTotalItems());
        assertEquals(new BigDecimal("50000000"), response.getTotalPrice());

        verify(cartRepository).save(cart);
        verify(cartItemRepository).findByIdAndCartId(ITEM_ID, CART_ID);
    }

    // ==================== REMOVE ITEM ====================

    @Test
    void removeItem_shouldRemoveItemFromCart() {
        Cart cart = createCart();
        CartItem item = createCartItem(2);
        cart.addItem(item);

        mockExistingCart(cart);
        when(cartItemRepository.findByIdAndCartId(ITEM_ID, CART_ID))
                .thenReturn(Optional.of(item));

        CartResponse response = cartService.removeItem(ITEM_ID);

        assertNotNull(response);
        assertTrue(cart.getItems().isEmpty());
        assertTrue(response.getItems().isEmpty());
        assertEquals(0, response.getTotalItems());
        assertEquals(0, response.getSelectedItems());
        assertEquals(BigDecimal.ZERO, response.getTotalPrice());
        assertNull(item.getCart());

        verify(cartItemRepository).findByIdAndCartId(ITEM_ID, CART_ID);
        verify(cartRepository).save(cart);
    }

    @Test
    void removeItem_shouldThrowWhenItemDoesNotExist() {
        Cart cart = createCart();

        mockExistingCart(cart);
        when(cartItemRepository.findByIdAndCartId(ITEM_ID, CART_ID))
                .thenReturn(Optional.empty());

        assertThrows(AppException.class, () -> cartService.removeItem(ITEM_ID));

        verify(cartRepository, never()).save(any(Cart.class));
    }

    // ==================== CLEAR CART ====================

    @Test
    void clearCart_shouldRemoveAllItems() {
        Cart cart = createCart();
        cart.addItem(createCartItem(2));
        cart.addItem(createCartItem(3));

        mockExistingCart(cart);

        assertEquals(2, cart.getItems().size());

        cartService.clearCart();

        assertTrue(cart.getItems().isEmpty());

        verify(cartRepository).findByUserIdForUpdate(USER_ID);
        verify(cartRepository).save(cart);
    }

    @Test
    void clearCart_shouldThrowWhenCartDoesNotExist() {
        when(cartRepository.findByUserIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(AppException.class, () -> cartService.clearCart());

        verify(cartRepository, never()).save(any(Cart.class));
    }

    // ==================== UPDATE CART WITHOUT CART ====================

    @Test
    void updateQuantity_shouldThrowWhenCartDoesNotExist() {
        UpdateCartItemRequest request = new UpdateCartItemRequest();
        request.setQuantity(5);

        when(cartRepository.findByUserIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                AppException.class,
                () -> cartService.updateQuantity(ITEM_ID, request)
        );

        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void updateSelection_shouldThrowWhenCartDoesNotExist() {
        SelectCartItemRequest request = new SelectCartItemRequest();
        request.setSelected(false);

        when(cartRepository.findByUserIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                AppException.class,
                () -> cartService.updateSelection(ITEM_ID, request)
        );

        verify(cartRepository, never()).save(any(Cart.class));
    }

    // ==================== TEST DATA ====================

    private void mockExistingCart(Cart cart) {
        when(cartRepository.findByUserIdForUpdate(USER_ID))
                .thenReturn(Optional.of(cart));
    }

    private Cart createCart() {
        Cart cart = new Cart();
        cart.setId(CART_ID);
        cart.setUserId(USER_ID);
        cart.setItems(new ArrayList<>());
        return cart;
    }

    private CartItem createCartItem(int quantity) {
        CartItem item = CartItem.builder()
                .id(ITEM_ID)
                .productType(ProductType.PHONE)
                .productId(PRODUCT_ID)
                .optionKey("PHONE:256GB:BLACK")
                .optionType("256GB")
                .optionColor("Black")
                .productName("iPhone")
                .productImage("iphone.webp")
                .unitPrice(UNIT_PRICE)
                .quantity(quantity)
                .selected(true)
                .build();

        return item;
    }

    private ResolvedCartProduct createResolvedProduct() {
        return ResolvedCartProduct.builder()
                .productType(ProductType.PHONE)
                .productId(PRODUCT_ID)
                .optionKey("PHONE:256GB:BLACK")
                .optionType("256GB")
                .optionColor("Black")
                .productName("iPhone")
                .productImage("iphone.webp")
                .unitPrice(UNIT_PRICE)
                .build();
    }

    private AddCartItemRequest createAddRequest(int quantity) {
        AddCartItemRequest request = new AddCartItemRequest();
        request.setProductType(ProductType.PHONE);
        request.setProductId(PRODUCT_ID);
        request.setOptionType("256GB");
        request.setOptionColor("Black");
        request.setQuantity(quantity);
        return request;
    }
}
