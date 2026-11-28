package com.huumod.ecommerce.order.controller;

import com.huumod.ecommerce.contract.ApiResponse;
import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.order.dto.request.UpdateOrderStatusRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.dto.response.OrderSummaryResponse;
import com.huumod.ecommerce.order.service.OrderAdminService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/orders/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderAdminController {

    OrderAdminService orderAdminService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderSummaryResponse>>> getAllOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) OrderStatus status
    ) {

        var response = orderAdminService.getAllOrders(
                page,
                size,
                status
        );

        return ResponseEntity.ok(
                ApiResponse.<PageResponse<OrderSummaryResponse>>builder()
                        .code(1000)
                        .message("Orders retrieved successfully")
                        .results(response)
                        .build()
        );
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @PathVariable String orderId
    ) {

        var response = orderAdminService.getOrder(orderId);

        return ResponseEntity.ok(
                ApiResponse.<OrderResponse>builder()
                        .code(1000)
                        .message("Order retrieved successfully")
                        .results(response)
                        .build()
        );
    }

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @PathVariable String orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {

        var response = orderAdminService.updateStatus(
                orderId,
                request
        );

        return ResponseEntity.ok(
                ApiResponse.<OrderResponse>builder()
                        .code(1000)
                        .message("Order status updated successfully")
                        .results(response)
                        .build()
        );
    }
}