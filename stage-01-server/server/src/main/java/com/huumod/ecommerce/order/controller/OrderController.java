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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/orders")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderController {

    OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey
    ) {

        OrderResponse response = orderService.createOrder(
                request,
                idempotencyKey
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.<OrderResponse>builder()
                        .code(1000)
                        .message("Order created successfully")
                        .results(response)
                        .build());
    }

    @GetMapping("/my-orders")
    public ResponseEntity<ApiResponse<PageResponse<OrderSummaryResponse>>> getMyOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {

        var response = orderService.getMyOrders(page, size);

        return ResponseEntity.ok(
                ApiResponse.<PageResponse<OrderSummaryResponse>>builder()
                        .code(1000)
                        .message("Orders retrieved successfully")
                        .results(response)
                        .build()
        );
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getMyOrder(
            @PathVariable String orderId
    ) {

        var response = orderService.getMyOrder(orderId);

        return ResponseEntity.ok(
                ApiResponse.<OrderResponse>builder()
                        .code(1000)
                        .message("Order retrieved successfully")
                        .results(response)
                        .build()
        );
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @PathVariable String orderId,
            @Valid @RequestBody CancelOrderRequest request
    ) {

        var response = orderService.cancelOrder(orderId, request);

        return ResponseEntity.ok(
                ApiResponse.<OrderResponse>builder()
                        .code(1000)
                        .message("Order cancelled successfully")
                        .results(response)
                        .build()
        );
    }
}