package com.huumod.ecommerce.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huumod.ecommerce.contract.constant.PaymentMethod;
import com.huumod.ecommerce.order.dto.request.CreateOrderRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    private static final String BASE_URL = "/api/v1/orders";

    @Mock
    OrderService orderService;

    MockMvc mockMvc;
    ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new OrderController(orderService))
                .build();
    }

    @Test
    void createOrder_shouldReturnCreatedSuccessfully() throws Exception {

        CreateOrderRequest request = createRequest();

        when(orderService.createOrder(any(), eq("checkout-key-001")))
                .thenReturn(OrderResponse.builder()
                        .id("order-1")
                        .orderCode("ORD-20261129-ABC123")
                        .build());

        mockMvc.perform(post(BASE_URL)
                        .header("Idempotency-Key", "checkout-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.message").value("Order created successfully"))
                .andExpect(jsonPath("$.results.id").value("order-1"))
                .andExpect(jsonPath("$.results.orderCode").value("ORD-20261129-ABC123"));

        verify(orderService).createOrder(any(), eq("checkout-key-001"));
    }

    @Test
    void createOrder_shouldRejectMissingIdempotencyKey() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest())))
                .andExpect(status().isBadRequest());

        verify(orderService, never()).createOrder(any(), anyString());
    }

    @Test
    void createOrder_shouldRejectInvalidRequest() throws Exception {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .recipientName("")
                .recipientPhone("")
                .province("")
                .district("")
                .ward("")
                .addressLine("")
                .paymentMethod(null)
                .build();

        mockMvc.perform(post(BASE_URL)
                        .header("Idempotency-Key", "checkout-key-002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(orderService, never()).createOrder(any(), anyString());
    }

    private CreateOrderRequest createRequest() {

        return CreateOrderRequest.builder()
                .recipientName("Nguyen Van A")
                .recipientPhone("0900000000")
                .province("Ha Noi")
                .district("Cau Giay")
                .ward("Dich Vong")
                .addressLine("123 Example Street")
                .paymentMethod(PaymentMethod.COD)
                .build();
    }
}