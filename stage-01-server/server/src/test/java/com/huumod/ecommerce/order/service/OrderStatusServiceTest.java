package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.constant.OrderStatus;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.order.entity.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderStatusServiceTest {

    @Mock
    OrderInventoryService inventoryService;

    @InjectMocks
    OrderStatusService service;

    @Test
    void changeStatus_shouldConfirmPendingOrder() {

        Order order = Order.builder()
                .id("order-1")
                .status(OrderStatus.PENDING)
                .build();

        service.changeStatus(
                order,
                OrderStatus.CONFIRMED,
                "admin-1",
                "Order confirmed"
        );

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(1, order.getStatusHistories().size());

        assertEquals(
                OrderStatus.PENDING,
                order.getStatusHistories().getFirst().getOldStatus()
        );

        assertEquals(
                OrderStatus.CONFIRMED,
                order.getStatusHistories().getFirst().getNewStatus()
        );

        verify(inventoryService, never()).consumeStock(anyString());
        verify(inventoryService, never()).releaseStock(anyString());
    }

    @Test
    void changeStatus_shouldConsumeStockWhenShipping() {

        Order order = Order.builder()
                .id("order-1")
                .status(OrderStatus.PROCESSING)
                .build();

        service.changeStatus(
                order,
                OrderStatus.SHIPPING,
                "admin-1",
                "Shipping order"
        );

        assertEquals(OrderStatus.SHIPPING, order.getStatus());

        verify(inventoryService).consumeStock("order-1");
    }

    @Test
    void changeStatus_shouldReleaseStockWhenCancelled() {

        Order order = Order.builder()
                .id("order-1")
                .status(OrderStatus.PENDING)
                .build();

        service.changeStatus(
                order,
                OrderStatus.CANCELLED,
                "admin-1",
                "Customer requested cancellation"
        );

        assertEquals(OrderStatus.CANCELLED, order.getStatus());

        verify(inventoryService).releaseStock("order-1");
    }

    @Test
    void changeStatus_shouldRejectInvalidTransition() {

        Order order = Order.builder()
                .id("order-1")
                .status(OrderStatus.PENDING)
                .build();

        assertThrows(
                AppException.class,
                () -> service.changeStatus(
                        order,
                        OrderStatus.SHIPPING,
                        "admin-1",
                        "Invalid transition"
                )
        );

        verify(inventoryService, never()).consumeStock(anyString());
    }

    @Test
    void validateCancellation_shouldRejectDeliveredOrder() {

        Order order = Order.builder()
                .status(OrderStatus.DELIVERED)
                .build();

        assertThrows(
                AppException.class,
                () -> service.validateCancellation(order)
        );
    }

    @Test
    void validateCancellation_shouldRejectAlreadyCancelledOrder() {

        Order order = Order.builder()
                .status(OrderStatus.CANCELLED)
                .build();

        assertThrows(
                AppException.class,
                () -> service.validateCancellation(order)
        );
    }
}