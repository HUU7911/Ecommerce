package com.huumod.ecommerce.order.controller;

import com.huumod.ecommerce.contract.ApiResponse;
import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.order.dto.request.CancelOrderRequest;
import com.huumod.ecommerce.order.dto.request.CreateOrderRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.dto.response.OrderSummaryResponse;
import com.huumod.ecommerce.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/orders")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderController {

    OrderService orderService;

    @PostMapping
    public ApiResponse<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey
    ) {
        return ApiResponse.<OrderResponse>builder()
                .message("Order created successfully")
                .results(orderService.createOrder(request, idempotencyKey))
                .build();
    }

    @GetMapping("/my-orders")
    public ApiResponse<PageResponse<OrderSummaryResponse>> getMyOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.<PageResponse<OrderSummaryResponse>>builder()
                .message("Orders retrieved successfully")
                .results(orderService.getMyOrders(page, size))
                .build();
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderResponse> getMyOrder(@PathVariable String orderId) {
        return ApiResponse.<OrderResponse>builder()
                .message("Order retrieved successfully")
                .results(orderService.getMyOrder(orderId))
                .build();
    }

    @PostMapping("/{orderId}/cancel")
    public ApiResponse<OrderResponse> cancelOrder(
            @PathVariable String orderId,
            @Valid @RequestBody CancelOrderRequest request
    ) {
        return ApiResponse.<OrderResponse>builder()
                .message("Order cancelled successfully")
                .results(orderService.cancelOrder(orderId, request))
                .build();
    }
}