package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.entity.Cart;
import com.huumod.ecommerce.cart.entity.CartItem;
import com.huumod.ecommerce.cart.entity.ResolvedCartProduct;
import com.huumod.ecommerce.cart.repository.CartRepository;
import com.huumod.ecommerce.cart.service.CartProductResolver;
import com.huumod.ecommerce.contract.constant.PaymentMethod;
import com.huumod.ecommerce.contract.constant.ProductType;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.order.dto.request.CreateOrderRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.entity.Order;
import com.huumod.ecommerce.order.mapper.OrderMapper;
import com.huumod.ecommerce.order.repository.OrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    OrderRepository orderRepository;

    @Mock
    CartRepository cartRepository;

    @Mock
    CartProductResolver productResolver;

    @Mock
    OrderMapper orderMapper;

    @Mock
    OrderCalculationService calculationService;

    @Mock
    OrderInventoryService inventoryService;

    @Mock
    OrderStatusService statusService;

    @InjectMocks
    OrderService service;

    Cart cart;
    CartItem selectedItem;
    CartItem unselectedItem;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "user-1",
                        "token",
                        List.of()
                )
        );

        cart = Cart.builder()
                .id("cart-1")
                .userId("user-1")
                .items(new ArrayList<>())
                .build();

        selectedItem = CartItem.builder()
                .id("item-1")
                .productType(ProductType.PHONE)
                .productId("phone-1")
                .optionKey("PHONE:128GB:black")
                .optionType("128GB")
                .optionColor("Black")
                .quantity(2)
                .selected(true)
                .build();

        unselectedItem = CartItem.builder()
                .id("item-2")
                .productType(ProductType.ACCESSORY)
                .productId("accessory-1")
                .optionKey("ACCESSORY:CASE:")
                .optionType("CASE")
                .quantity(1)
                .selected(false)
                .build();

        cart.addItem(selectedItem);
        cart.addItem(unselectedItem);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createOrder_shouldCreateOrderAndRemoveSelectedCartItems() {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .recipientName("Nguyen Van A")
                .recipientPhone("0900000000")
                .province("Ha Noi")
                .district("Cau Giay")
                .ward("Dich Vong")
                .addressLine("123 Example")
                .paymentMethod(PaymentMethod.COD)
                .build();

        ResolvedCartProduct resolvedProduct = ResolvedCartProduct.builder()
                .productType(ProductType.PHONE)
                .productId("phone-1")
                .productName("iPhone")
                .productImage("image.webp")
                .optionType("128GB")
                .optionColor("Black")
                .optionKey("PHONE:128GB:black")
                .unitPrice(new BigDecimal("100000"))
                .build();

        when(orderRepository.findByUserIdAndIdempotencyKey("user-1", "key-1"))
                .thenReturn(Optional.empty());

        when(cartRepository.findByUserIdForUpdate("user-1"))
                .thenReturn(Optional.of(cart));

        when(productResolver.resolve(any(AddCartItemRequest.class)))
                .thenReturn(resolvedProduct);

        when(calculationService.calculateItemTotal(
                any(BigDecimal.class),
                anyInt()
        )).thenReturn(new BigDecimal("200000"));

        when(calculationService.calculateSubtotal(anyList()))
                .thenReturn(new BigDecimal("200000"));

        when(calculationService.calculateShippingFee(any()))
                .thenReturn(new BigDecimal("30000"));

        when(calculationService.calculateDiscount(any()))
                .thenReturn(BigDecimal.ZERO);

        when(calculationService.calculateTotal(any(), any(), any()))
                .thenReturn(new BigDecimal("230000"));

        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> {
                    Order order = invocation.getArgument(0);
                    order.setId("order-1");
                    return order;
                });

        OrderResponse expectedResponse = OrderResponse.builder()
                .id("order-1")
                .orderCode("ORD-TEST")
                .build();

        when(orderMapper.toResponse(any(Order.class)))
                .thenReturn(expectedResponse);

        OrderResponse response = service.createOrder(request, "key-1");

        assertEquals("order-1", response.getId());
        assertEquals(1, cart.getItems().size());
        assertSame(unselectedItem, cart.getItems().getFirst());

        verify(inventoryService).reserveStock(eq("order-1"), anyList());
        verify(cartRepository).save(cart);
        verify(orderRepository).saveAndFlush(any(Order.class));
    }

    @Test
    void createOrder_shouldReturnExistingOrderForSameIdempotencyKey() {

        Order existingOrder = Order.builder()
                .id("order-existing")
                .userId("user-1")
                .build();

        when(orderRepository.findByUserIdAndIdempotencyKey("user-1", "key-1"))
                .thenReturn(Optional.of(existingOrder));

        when(orderMapper.toResponse(existingOrder))
                .thenReturn(OrderResponse.builder()
                        .id("order-existing")
                        .build());

        OrderResponse response = service.createOrder(
                CreateOrderRequest.builder()
                        .paymentMethod(PaymentMethod.COD)
                        .build(),
                "key-1"
        );

        assertEquals("order-existing", response.getId());

        verify(cartRepository, never()).findByUserIdForUpdate(anyString());
        verify(inventoryService, never()).reserveStock(anyString(), anyList());
    }

    @Test
    void createOrder_shouldRejectEmptySelectedItems() {

        cart.getItems().forEach(item -> item.setSelected(false));

        when(orderRepository.findByUserIdAndIdempotencyKey("user-1", "key-1"))
                .thenReturn(Optional.empty());

        when(cartRepository.findByUserIdForUpdate("user-1"))
                .thenReturn(Optional.of(cart));

        assertThrows(
                AppException.class,
                () -> service.createOrder(
                        CreateOrderRequest.builder()
                                .paymentMethod(PaymentMethod.COD)
                                .build(),
                        "key-1"
                )
        );

        verify(orderRepository, never()).saveAndFlush(any(Order.class));
        verify(inventoryService, never()).reserveStock(anyString(), anyList());
    }
}