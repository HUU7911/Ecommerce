package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.cart.dto.request.AddCartItemRequest;
import com.huumod.ecommerce.cart.entity.Cart;
import com.huumod.ecommerce.cart.entity.CartItem;
import com.huumod.ecommerce.cart.entity.ResolvedCartProduct;
import com.huumod.ecommerce.cart.repository.CartRepository;
import com.huumod.ecommerce.cart.service.CartProductResolver;
import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.contract.constant.PaymentStatus;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.order.dto.request.CancelOrderRequest;
import com.huumod.ecommerce.order.dto.request.CreateOrderRequest;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.dto.response.OrderSummaryResponse;
import com.huumod.ecommerce.order.entity.Order;
import com.huumod.ecommerce.order.entity.OrderItem;
import com.huumod.ecommerce.order.entity.OrderStatusHistory;
import com.huumod.ecommerce.order.mapper.OrderMapper;
import com.huumod.ecommerce.order.repository.OrderRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderService {

    OrderRepository orderRepository;
    CartRepository cartRepository;

    CartProductResolver productResolver;

    OrderMapper orderMapper;
    OrderCalculationService calculationService;
    OrderInventoryService inventoryService;
    OrderStatusService statusService;

    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request,
            String idempotencyKey
    ) {

        String userId = getCurrentUserId();

        validateIdempotencyKey(idempotencyKey);
        statusService.validatePaymentMethod(request.getPaymentMethod());

        var existingOrder = orderRepository.findByUserIdAndIdempotencyKey(
                userId,
                idempotencyKey
        );

        if (existingOrder.isPresent())
            return getOrderResponse(existingOrder.get());

        Cart cart = cartRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new AppException(ErrorCode.CART_NOT_FOUND));

        existingOrder = orderRepository.findByUserIdAndIdempotencyKey(
                userId,
                idempotencyKey
        );

        if (existingOrder.isPresent())
            return getOrderResponse(existingOrder.get());

        List<CartItem> selectedItems = cart.getItems().stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()))
                .toList();

        if (selectedItems.isEmpty())
            throw new AppException(ErrorCode.ORDER_EMPTY_CART);

        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : selectedItems) {

            ResolvedCartProduct product = productResolver.resolve(
                    AddCartItemRequest.builder()
                            .productType(cartItem.getProductType())
                            .productId(cartItem.getProductId())
                            .optionType(cartItem.getOptionType())
                            .optionColor(cartItem.getOptionColor())
                            .quantity(cartItem.getQuantity())
                            .build()
            );

            OrderItem item = buildOrderItem(cartItem, product);

            orderItems.add(item);
        }

        BigDecimal subtotal = calculationService.calculateSubtotal(orderItems);

        BigDecimal shippingFee =
                calculationService.calculateShippingFee(subtotal);

        BigDecimal discountAmount =
                calculationService.calculateDiscount(subtotal);

        BigDecimal totalAmount = calculationService.calculateTotal(
                subtotal,
                shippingFee,
                discountAmount
        );

        Order order = Order.builder()
                .orderCode(generateOrderCode())
                .userId(userId)
                .status(OrderStatus.PENDING)
                .paymentStatus(PaymentStatus.UNPAID)
                .paymentMethod(request.getPaymentMethod())
                .subtotal(subtotal)
                .shippingFee(shippingFee)
                .discountAmount(discountAmount)
                .totalAmount(totalAmount)
                .recipientName(request.getRecipientName())
                .recipientPhone(request.getRecipientPhone())
                .province(request.getProvince())
                .district(request.getDistrict())
                .ward(request.getWard())
                .addressLine(request.getAddressLine())
                .note(request.getNote())
                .idempotencyKey(idempotencyKey)
                .build();

        orderItems.forEach(order::addItem);

        order.addStatusHistory(
                OrderStatusHistory.builder()
                        .oldStatus(null)
                        .newStatus(OrderStatus.PENDING)
                        .changedBy(userId)
                        .note("Order created")
                        .build()
        );

        orderRepository.saveAndFlush(order);

        inventoryService.reserveStock(order.getId(), order.getItems());

        selectedItems.forEach(cart::removeItem);

        cartRepository.save(cart);

        return getOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(String orderId) {

        String userId = getCurrentUserId();

        Order order = orderRepository.findByIdAndUserIdWithItems(orderId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        return getOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getMyOrders(
            int page,
            int size
    ) {

        validatePagination(page, size);

        String userId = getCurrentUserId();

        Pageable pageable = PageRequest.of(
                page - 1,
                size,
                Sort.by("createdAt").descending()
        );

        var pageData = orderRepository.findAllByUserId(userId, pageable);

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

    @Transactional
    public OrderResponse cancelOrder(
            String orderId,
            CancelOrderRequest request
    ) {

        String userId = getCurrentUserId();

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.getUserId().equals(userId))
            throw new AppException(ErrorCode.ORDER_ACCESS_DENIED);

        statusService.validateCancellation(order);

        statusService.changeStatus(
                order,
                OrderStatus.CANCELLED,
                userId,
                request.getReason()
        );

        order.setCancelReason(request.getReason());

        return getOrderResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderResponse(Order order) {
        return orderMapper.toResponse(order);
    }

    private OrderItem buildOrderItem(
            CartItem cartItem,
            ResolvedCartProduct product
    ) {

        if (cartItem.getQuantity() == null || cartItem.getQuantity() <= 0)
            throw new AppException(ErrorCode.INVALID_QUANTITY);

        BigDecimal unitPrice = product.getUnitPrice();

        BigDecimal totalPrice = calculationService.calculateItemTotal(
                unitPrice,
                cartItem.getQuantity()
        );

        return OrderItem.builder()
                .productType(product.getProductType())
                .productId(product.getProductId())
                .productName(product.getProductName())
                .productImage(product.getProductImage())
                .optionKey(product.getOptionKey())
                .optionType(product.getOptionType())
                .optionColor(product.getOptionColor())
                .unitPrice(unitPrice)
                .quantity(cartItem.getQuantity())
                .totalPrice(totalPrice)
                .build();
    }

    private String generateOrderCode() {

        String date = LocalDate.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd")
        );

        String random = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase();

        return "ORD-" + date + "-" + random;
    }

    private void validateIdempotencyKey(String key) {

        if (!StringUtils.hasText(key) || key.length() > 255)
            throw new AppException(ErrorCode.INVALID_KEY);
    }

    private void validatePagination(int page, int size) {

        if (page < 1 || size < 1 || size > 100)
            throw new IllegalArgumentException("Invalid pagination parameters");
    }

    private String getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null)
            throw new AppException(ErrorCode.UNAUTHENTICATED);

        return authentication.getName();
    }
}