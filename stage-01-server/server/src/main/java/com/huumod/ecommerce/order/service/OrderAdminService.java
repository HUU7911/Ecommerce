package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.order.dto.request.UpdateOrderStatusRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.dto.response.OrderSummaryResponse;
import com.huumod.ecommerce.order.entity.Order;
import com.huumod.ecommerce.order.mapper.OrderMapper;
import com.huumod.ecommerce.order.repository.OrderRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderAdminService {

    OrderRepository orderRepository;
    OrderMapper orderMapper;
    OrderStatusService statusService;

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getAllOrders(
            int page,
            int size,
            OrderStatus status
    ) {

        validatePagination(page, size);

        var pageable = PageRequest.of(
                page - 1,
                size,
                Sort.by("createdAt").descending()
        );

        var pageData = status == null
                ? orderRepository.findAll(pageable)
                : orderRepository.findAllByStatus(status, pageable);

        return PageResponse.<OrderSummaryResponse>builder()
                .currentPage(page)
                .pageSize(pageData.getSize())
                .totalPages(pageData.getTotalPages())
                .totalElements(pageData.getTotalElements())
                .data(pageData.getContent().stream()
                        .map(orderMapper::toSummaryResponse)
                        .toList())
                .build();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderId) {

        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(
            String orderId,
            UpdateOrderStatusRequest request
    ) {

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (request.getStatus() == OrderStatus.CANCELLED) {
            if (!StringUtils.hasText(request.getNote()))
                throw new AppException(ErrorCode.INVALID_KEY);

            order.setCancelReason(request.getNote());
        }

        statusService.changeStatus(
                order,
                request.getStatus(),
                getCurrentUserId(),
                request.getNote()
        );

        return orderMapper.toResponse(orderRepository.save(order));
    }

    private void validatePagination(int page, int size) {

        if (page < 1 || size < 1 || size > 100)
            throw new IllegalArgumentException("Invalid pagination parameters");
    }

    private String getCurrentUserId() {

        var authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated())
            throw new AppException(ErrorCode.UNAUTHENTICATED);

        return authentication.getName();
    }
}