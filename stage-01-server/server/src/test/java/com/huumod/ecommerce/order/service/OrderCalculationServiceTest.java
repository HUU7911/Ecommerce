package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.order.entity.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderCalculationServiceTest {

    OrderCalculationService service;

    @BeforeEach
    void setUp() {
        service = new OrderCalculationService();
        ReflectionTestUtils.setField(
                service,
                "defaultShippingFee",
                new BigDecimal("30000")
        );
    }

    @Test
    void calculateItemTotal_shouldReturnCorrectTotal() {

        BigDecimal result = service.calculateItemTotal(
                new BigDecimal("100000"),
                3
        );

        assertEquals(new BigDecimal("300000.00"), result);
    }

    @Test
    void calculateItemTotal_shouldRejectNegativePrice() {

        assertThrows(
                AppException.class,
                () -> service.calculateItemTotal(
                        new BigDecimal("-100"),
                        1
                )
        );
    }

    @Test
    void calculateItemTotal_shouldRejectInvalidQuantity() {

        assertThrows(
                AppException.class,
                () -> service.calculateItemTotal(
                        new BigDecimal("100"),
                        0
                )
        );
    }

    @Test
    void calculateSubtotal_shouldReturnSumOfItems() {

        List<OrderItem> items = List.of(
                OrderItem.builder()
                        .totalPrice(new BigDecimal("100000"))
                        .build(),
                OrderItem.builder()
                        .totalPrice(new BigDecimal("200000"))
                        .build(),
                OrderItem.builder()
                        .totalPrice(new BigDecimal("300000"))
                        .build()
        );

        BigDecimal result = service.calculateSubtotal(items);

        assertEquals(new BigDecimal("600000.00"), result);
    }

    @Test
    void calculateSubtotal_shouldRejectEmptyItems() {

        assertThrows(
                AppException.class,
                () -> service.calculateSubtotal(List.of())
        );
    }

    @Test
    void calculateShippingFee_shouldReturnDefaultFee() {

        BigDecimal result = service.calculateShippingFee(
                new BigDecimal("500000")
        );

        assertEquals(new BigDecimal("30000"), result);
    }

    @Test
    void calculateTotal_shouldReturnCorrectAmount() {

        BigDecimal result = service.calculateTotal(
                new BigDecimal("500000"),
                new BigDecimal("30000"),
                new BigDecimal("50000")
        );

        assertEquals(new BigDecimal("480000.00"), result);
    }

    @Test
    void calculateTotal_shouldRejectDiscountGreaterThanSubtotal() {

        assertThrows(
                AppException.class,
                () -> service.calculateTotal(
                        new BigDecimal("100000"),
                        new BigDecimal("30000"),
                        new BigDecimal("150000")
                )
        );
    }
}