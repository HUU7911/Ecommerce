package com.huumod.ecommerce.controller;

import com.huumod.contract.ApiResponse;
import com.huumod.contract.PageResponse;
import com.huumod.contract.constant.OrderStatus;
import com.huumod.order.dto.request.UpdateOrderStatusRequest;
import com.huumod.order.dto.response.OrderResponse;
import com.huumod.order.dto.response.OrderSummaryResponse;
import com.huumod.order.service.OrderAdminService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/orders/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderAdminController {

    OrderAdminService orderAdminService;

    @GetMapping
    public ApiResponse<PageResponse<OrderSummaryResponse>> getAllOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) OrderStatus status
    ) {
        return ApiResponse.<PageResponse<OrderSummaryResponse>>builder()
                .message("Orders retrieved successfully")
                .results(orderAdminService.getAllOrders(page, size, status))
                .build();
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderResponse> getOrder(@PathVariable String orderId) {
        return ApiResponse.<OrderResponse>builder()
                .message("Order retrieved successfully")
                .results(orderAdminService.getOrder(orderId))
                .build();
    }

    @PatchMapping("/{orderId}/status")
    public ApiResponse<OrderResponse> updateStatus(
            @PathVariable String orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ApiResponse.<OrderResponse>builder()
                .message("Order status updated successfully")
                .results(orderAdminService.updateStatus(orderId, request))
                .build();
    }
}