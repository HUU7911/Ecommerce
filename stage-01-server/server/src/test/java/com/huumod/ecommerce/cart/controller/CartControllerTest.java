package com.huumod.ecommerce.cart.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.SelectCartItemRequest;
import com.huumod.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.huumod.ecommerce.cart.dto.response.CartResponse;
import com.huumod.ecommerce.cart.service.CartService;
import com.huumod.ecommerce.contract.constant.ProductType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

    private static final String BASE_URL = "/cart";
    private static final String ITEM_ID = "item-001";
    private static final String PRODUCT_ID = "product-001";

    @Mock
    private CartService cartService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        CartController cartController = new CartController(cartService);

        objectMapper = new ObjectMapper();

        mockMvc = MockMvcBuilders
                .standaloneSetup(cartController)
                .build();
    }

    // ==================== GET CART ====================

    @Test
    void getCart_shouldReturnCartSuccessfully() throws Exception {
        CartResponse response = createCartResponse();

        when(cartService.getCart()).thenReturn(response);

        mockMvc.perform(get(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.results.id").value("cart-001"))
                .andExpect(jsonPath("$.results.totalItems").value(2))
                .andExpect(jsonPath("$.results.selectedItems").value(2))
                .andExpect(jsonPath("$.results.totalPrice").value(50000000))
                .andExpect(jsonPath("$.results.selectedTotalPrice").value(50000000))
                .andExpect(jsonPath("$.results.items.length()").value(1))
                .andExpect(jsonPath("$.results.items[0].productId").value(PRODUCT_ID))
                .andExpect(jsonPath("$.results.items[0].quantity").value(2));

        verify(cartService).getCart();
    }

    // ==================== ADD ITEM ====================

    @Test
    void addItem_shouldReturnCartSuccessfully() throws Exception {
        AddCartItemRequest request = createAddRequest();
        CartResponse response = createCartResponse();

        when(cartService.addItem(any(AddCartItemRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(BASE_URL + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Add product to cart successfully"))
                .andExpect(jsonPath("$.results.id").value("cart-001"))
                .andExpect(jsonPath("$.results.totalItems").value(2))
                .andExpect(jsonPath("$.results.items[0].productId").value(PRODUCT_ID));

        verify(cartService).addItem(any(AddCartItemRequest.class));
    }

    // ==================== UPDATE QUANTITY ====================

    @Test
    void updateQuantity_shouldReturnCartSuccessfully() throws Exception {
        UpdateCartItemRequest request = new UpdateCartItemRequest();
        request.setQuantity(5);

        CartResponse response = createCartResponse();

        when(cartService.updateQuantity(eq(ITEM_ID), any(UpdateCartItemRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch(BASE_URL + "/items/{itemId}", ITEM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Update cart item successfully"))
                .andExpect(jsonPath("$.results.id").value("cart-001"))
                .andExpect(jsonPath("$.results.totalItems").value(2));

        verify(cartService).updateQuantity(eq(ITEM_ID), any(UpdateCartItemRequest.class));
    }

    // ==================== UPDATE SELECTION ====================

    @Test
    void updateSelection_shouldReturnCartSuccessfully() throws Exception {
        SelectCartItemRequest request = new SelectCartItemRequest();
        request.setSelected(false);

        CartResponse response = createCartResponse();

        when(cartService.updateSelection(eq(ITEM_ID), any(SelectCartItemRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch(BASE_URL + "/items/{itemId}/selection", ITEM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Update cart item selection successfully"))
                .andExpect(jsonPath("$.results.id").value("cart-001"));

        verify(cartService).updateSelection(eq(ITEM_ID), any(SelectCartItemRequest.class));
    }

    // ==================== REMOVE ITEM ====================

    @Test
    void removeItem_shouldReturnCartSuccessfully() throws Exception {
        CartResponse response = CartResponse.builder()
                .id("cart-001")
                .totalItems(0)
                .selectedItems(0)
                .totalPrice(BigDecimal.ZERO)
                .selectedTotalPrice(BigDecimal.ZERO)
                .items(List.of())
                .build();

        when(cartService.removeItem(ITEM_ID)).thenReturn(response);

        mockMvc.perform(delete(BASE_URL + "/items/{itemId}", ITEM_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Remove cart item successfully"))
                .andExpect(jsonPath("$.results.id").value("cart-001"))
                .andExpect(jsonPath("$.results.totalItems").value(0))
                .andExpect(jsonPath("$.results.items.length()").value(0));

        verify(cartService).removeItem(ITEM_ID);
    }

    // ==================== CLEAR CART ====================

    @Test
    void clearCart_shouldReturnSuccessMessage() throws Exception {
        doNothing().when(cartService).clearCart();

        mockMvc.perform(delete(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Clear cart successfully"));

        verify(cartService).clearCart();
    }

    // ==================== TEST DATA ====================

    private CartResponse createCartResponse() {
        return CartResponse.builder()
                .id("cart-001")
                .totalItems(2)
                .selectedItems(2)
                .totalPrice(new BigDecimal("50000000"))
                .selectedTotalPrice(new BigDecimal("50000000"))
                .items(List.of(
                        com.huumod.ecommerce.cart.dto.response.CartItemResponse.builder()
                                .id(ITEM_ID)
                                .productType(ProductType.PHONE)
                                .productId(PRODUCT_ID)
                                .productName("iPhone")
                                .productImage("iphone.webp")
                                .optionType("256GB")
                                .optionColor("Black")
                                .unitPrice(new BigDecimal("25000000"))
                                .quantity(2)
                                .selected(true)
                                .totalPrice(new BigDecimal("50000000"))
                                .build()
                ))
                .build();
    }

    private AddCartItemRequest createAddRequest() {
        AddCartItemRequest request = new AddCartItemRequest();
        request.setProductType(ProductType.PHONE);
        request.setProductId(PRODUCT_ID);
        request.setOptionType("256GB");
        request.setOptionColor("Black");
        request.setQuantity(2);
        return request;
    }
}
