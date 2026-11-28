package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.constant.InventoryStatus;
import com.huumod.ecommerce.contract.constant.ProductType;
import com.huumod.ecommerce.contract.constant.ReservationStatus;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.inventory.entity.InventoryPhone;
import com.huumod.ecommerce.inventory.entity.PhoneReservation;
import com.huumod.ecommerce.inventory.repository.AccessoryReservationRepository;
import com.huumod.ecommerce.inventory.repository.InventoryAccessoryRepository;
import com.huumod.ecommerce.inventory.repository.InventoryPhoneRepository;
import com.huumod.ecommerce.inventory.repository.PhoneReservationRepository;
import com.huumod.ecommerce.order.entity.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderInventoryServiceTest {

    @Mock
    InventoryPhoneRepository inventoryPhoneRepository;

    @Mock
    InventoryAccessoryRepository inventoryAccessoryRepository;

    @Mock
    PhoneReservationRepository phoneReservationRepository;

    @Mock
    AccessoryReservationRepository accessoryReservationRepository;

    @InjectMocks
    OrderInventoryService service;

    InventoryPhone inventory;

    @BeforeEach
    void setUp() {
        inventory = InventoryPhone.builder()
                .id("inventory-1")
                .productId("phone-1")
                .quantity(10)
                .reservedQuantity(1)
                .status(InventoryStatus.ACTIVE)
                .build();
    }

    @Test
    void reserveStock_shouldReserveGroupedProductQuantity() {

        when(inventoryPhoneRepository.findByProductIdForUpdate("phone-1"))
                .thenReturn(Optional.of(inventory));

        List<OrderItem> items = List.of(
                OrderItem.builder()
                        .productType(ProductType.PHONE)
                        .productId("phone-1")
                        .quantity(2)
                        .build(),
                OrderItem.builder()
                        .productType(ProductType.PHONE)
                        .productId("phone-1")
                        .quantity(3)
                        .build()
        );

        service.reserveStock("order-1", items);

        assertEquals(6, inventory.getReservedQuantity());

        verify(inventoryPhoneRepository, times(1)).save(inventory);
        verify(phoneReservationRepository, times(1)).save(any(PhoneReservation.class));
    }

    @Test
    void reserveStock_shouldRejectInsufficientStock() {

        inventory.setQuantity(5);
        inventory.setReservedQuantity(3);

        when(inventoryPhoneRepository.findByProductIdForUpdate("phone-1"))
                .thenReturn(Optional.of(inventory));

        List<OrderItem> items = List.of(
                OrderItem.builder()
                        .productType(ProductType.PHONE)
                        .productId("phone-1")
                        .quantity(3)
                        .build()
        );

        assertThrows(
                AppException.class,
                () -> service.reserveStock("order-1", items)
        );

        assertEquals(3, inventory.getReservedQuantity());

        verify(phoneReservationRepository, never()).save(any());
    }

    @Test
    void reserveStock_shouldRejectInactiveInventory() {

        inventory.setStatus(InventoryStatus.INACTIVE);

        when(inventoryPhoneRepository.findByProductIdForUpdate("phone-1"))
                .thenReturn(Optional.of(inventory));

        List<OrderItem> items = List.of(
                OrderItem.builder()
                        .productType(ProductType.PHONE)
                        .productId("phone-1")
                        .quantity(1)
                        .build()
        );

        assertThrows(
                AppException.class,
                () -> service.reserveStock("order-1", items)
        );

        verify(phoneReservationRepository, never()).save(any());
    }

    @Test
    void releaseStock_shouldDecreaseReservedQuantity() {

        inventory.setReservedQuantity(4);

        PhoneReservation reservation = PhoneReservation.builder()
                .id("reservation-1")
                .inventory(inventory)
                .orderId("order-1")
                .quantity(2)
                .status(ReservationStatus.RESERVED)
                .build();

        when(phoneReservationRepository.findAllByOrderId("order-1"))
                .thenReturn(List.of(reservation));

        when(accessoryReservationRepository.findAllByOrderId("order-1"))
                .thenReturn(List.of());

        when(inventoryPhoneRepository.findByProductIdForUpdate("phone-1"))
                .thenReturn(Optional.of(inventory));

        service.releaseStock("order-1");

        assertEquals(2, inventory.getReservedQuantity());
        assertEquals(ReservationStatus.RELEASED, reservation.getStatus());

        verify(inventoryPhoneRepository).save(inventory);
        verify(phoneReservationRepository).save(reservation);
    }

    @Test
    void releaseStock_shouldNotReleaseReservationTwice() {

        PhoneReservation reservation = PhoneReservation.builder()
                .inventory(inventory)
                .orderId("order-1")
                .quantity(2)
                .status(ReservationStatus.RELEASED)
                .build();

        when(phoneReservationRepository.findAllByOrderId("order-1"))
                .thenReturn(List.of(reservation));

        when(accessoryReservationRepository.findAllByOrderId("order-1"))
                .thenReturn(List.of());

        service.releaseStock("order-1");

        assertEquals(1, inventory.getReservedQuantity());

        verify(inventoryPhoneRepository, never()).save(any());
    }

    @Test
    void consumeStock_shouldDecreaseQuantityAndReservedQuantity() {

        inventory.setQuantity(10);
        inventory.setReservedQuantity(4);

        PhoneReservation reservation = PhoneReservation.builder()
                .inventory(inventory)
                .orderId("order-1")
                .quantity(2)
                .status(ReservationStatus.RESERVED)
                .build();

        when(phoneReservationRepository.findAllByOrderId("order-1"))
                .thenReturn(List.of(reservation));

        when(accessoryReservationRepository.findAllByOrderId("order-1"))
                .thenReturn(List.of());

        when(inventoryPhoneRepository.findByProductIdForUpdate("phone-1"))
                .thenReturn(Optional.of(inventory));

        service.consumeStock("order-1");

        assertEquals(8, inventory.getQuantity());
        assertEquals(2, inventory.getReservedQuantity());
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());

        verify(inventoryPhoneRepository).save(inventory);
        verify(phoneReservationRepository).save(reservation);
    }
}