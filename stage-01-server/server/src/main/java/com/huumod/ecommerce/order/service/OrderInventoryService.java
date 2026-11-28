package com.huumod.ecommerce.order.service;

import com.huumod.ecommerce.contract.constant.InventoryStatus;
import com.huumod.ecommerce.contract.constant.ProductType;
import com.huumod.ecommerce.contract.constant.ReservationStatus;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.inventory.entity.AccessoryReservation;
import com.huumod.ecommerce.inventory.entity.InventoryAccessory;
import com.huumod.ecommerce.inventory.entity.InventoryPhone;
import com.huumod.ecommerce.inventory.entity.PhoneReservation;
import com.huumod.ecommerce.inventory.repository.AccessoryReservationRepository;
import com.huumod.ecommerce.inventory.repository.InventoryAccessoryRepository;
import com.huumod.ecommerce.inventory.repository.InventoryPhoneRepository;
import com.huumod.ecommerce.inventory.repository.PhoneReservationRepository;
import com.huumod.ecommerce.order.entity.OrderItem;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderInventoryService {

    InventoryPhoneRepository inventoryPhoneRepository;
    InventoryAccessoryRepository inventoryAccessoryRepository;

    PhoneReservationRepository phoneReservationRepository;
    AccessoryReservationRepository accessoryReservationRepository;

    private record ProductKey(ProductType type, String productId)
            implements Comparable<ProductKey> {

        @Override
        public int compareTo(ProductKey other) {
            int typeCompare = type.name().compareTo(other.type.name());

            return typeCompare != 0
                    ? typeCompare
                    : productId.compareTo(other.productId);
        }
    }

    @Transactional
    public void reserveStock(String orderId, List<OrderItem> items) {

        Map<ProductKey, Integer> quantities = aggregateQuantities(items);

        for (var entry : quantities.entrySet()) {

            ProductKey key = entry.getKey();
            Integer requestedQuantity = entry.getValue();

            if (key.type() == ProductType.PHONE) {
                reservePhone(orderId, key.productId(), requestedQuantity);
            } else {
                reserveAccessory(orderId, key.productId(), requestedQuantity);
            }
        }
    }

    private void reservePhone(
            String orderId,
            String productId,
            Integer requestedQuantity
    ) {

        InventoryPhone inventory = inventoryPhoneRepository
                .findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        validateInventory(inventory.getStatus(),
                inventory.getAvailableQuantity(),
                requestedQuantity);

        inventory.setReservedQuantity(
                Math.addExact(inventory.getReservedQuantity(), requestedQuantity)
        );

        PhoneReservation reservation = PhoneReservation.builder()
                .inventory(inventory)
                .orderId(orderId)
                .quantity(requestedQuantity)
                .status(ReservationStatus.RESERVED)
                .expiresAt(null)
                .build();

        inventoryPhoneRepository.save(inventory);
        phoneReservationRepository.save(reservation);
    }

    private void reserveAccessory(
            String orderId,
            String productId,
            Integer requestedQuantity
    ) {

        InventoryAccessory inventory = inventoryAccessoryRepository
                .findByProductIdForUpdate(productId)
                .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

        validateInventory(inventory.getStatus(),
                inventory.getAvailableQuantity(),
                requestedQuantity);

        inventory.setReservedQuantity(
                Math.addExact(inventory.getReservedQuantity(), requestedQuantity)
        );

        AccessoryReservation reservation = AccessoryReservation.builder()
                .inventory(inventory)
                .orderId(orderId)
                .quantity(requestedQuantity)
                .status(ReservationStatus.RESERVED)
                .expiresAt(null)
                .build();

        inventoryAccessoryRepository.save(inventory);
        accessoryReservationRepository.save(reservation);
    }

    @Transactional
    public void releaseStock(String orderId) {

        List<PhoneReservation> phoneReservations =
                phoneReservationRepository.findAllByOrderId(orderId);

        for (PhoneReservation reservation : phoneReservations) {

            if (reservation.getStatus() != ReservationStatus.RESERVED)
                continue;

            InventoryPhone inventory = inventoryPhoneRepository
                    .findByProductIdForUpdate(reservation.getInventory().getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

            if (inventory.getReservedQuantity() < reservation.getQuantity())
                throw new IllegalStateException("Invalid phone reserved quantity");

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() - reservation.getQuantity()
            );

            reservation.setStatus(ReservationStatus.RELEASED);

            inventoryPhoneRepository.save(inventory);
            phoneReservationRepository.save(reservation);
        }

        List<AccessoryReservation> accessoryReservations =
                accessoryReservationRepository.findAllByOrderId(orderId);

        for (AccessoryReservation reservation : accessoryReservations) {

            if (reservation.getStatus() != ReservationStatus.RESERVED)
                continue;

            InventoryAccessory inventory = inventoryAccessoryRepository
                    .findByProductIdForUpdate(reservation.getInventory().getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

            if (inventory.getReservedQuantity() < reservation.getQuantity())
                throw new IllegalStateException("Invalid accessory reserved quantity");

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() - reservation.getQuantity()
            );

            reservation.setStatus(ReservationStatus.RELEASED);

            inventoryAccessoryRepository.save(inventory);
            accessoryReservationRepository.save(reservation);
        }
    }

    @Transactional
    public void consumeStock(String orderId) {

        List<PhoneReservation> phoneReservations =
                phoneReservationRepository.findAllByOrderId(orderId);

        for (PhoneReservation reservation : phoneReservations) {

            if (reservation.getStatus() != ReservationStatus.RESERVED)
                throw new AppException(ErrorCode.RESERVATION_ALREADY_PROCESSED);

            InventoryPhone inventory = inventoryPhoneRepository
                    .findByProductIdForUpdate(reservation.getInventory().getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

            validateReservedQuantity(
                    inventory.getQuantity(),
                    inventory.getReservedQuantity(),
                    reservation.getQuantity()
            );

            inventory.setQuantity(
                    inventory.getQuantity() - reservation.getQuantity()
            );

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() - reservation.getQuantity()
            );

            reservation.setStatus(ReservationStatus.CONFIRMED);

            inventoryPhoneRepository.save(inventory);
            phoneReservationRepository.save(reservation);
        }

        List<AccessoryReservation> accessoryReservations =
                accessoryReservationRepository.findAllByOrderId(orderId);

        for (AccessoryReservation reservation : accessoryReservations) {

            if (reservation.getStatus() != ReservationStatus.RESERVED)
                throw new AppException(ErrorCode.RESERVATION_ALREADY_PROCESSED);

            InventoryAccessory inventory = inventoryAccessoryRepository
                    .findByProductIdForUpdate(reservation.getInventory().getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.INVENTORY_NOT_FOUND));

            validateReservedQuantity(
                    inventory.getQuantity(),
                    inventory.getReservedQuantity(),
                    reservation.getQuantity()
            );

            inventory.setQuantity(
                    inventory.getQuantity() - reservation.getQuantity()
            );

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() - reservation.getQuantity()
            );

            reservation.setStatus(ReservationStatus.CONFIRMED);

            inventoryAccessoryRepository.save(inventory);
            accessoryReservationRepository.save(reservation);
        }
    }

    private Map<ProductKey, Integer> aggregateQuantities(List<OrderItem> items) {

        Map<ProductKey, Integer> quantities = new TreeMap<>();

        for (OrderItem item : items) {

            if (item.getQuantity() == null || item.getQuantity() <= 0)
                throw new AppException(ErrorCode.INVALID_QUANTITY);

            ProductKey key = new ProductKey(
                    item.getProductType(),
                    item.getProductId()
            );

            quantities.merge(
                    key,
                    item.getQuantity(),
                    Math::addExact
            );
        }

        return quantities;
    }

    private void validateInventory(
            InventoryStatus status,
            Integer availableQuantity,
            Integer requestedQuantity
    ) {

        if (status != InventoryStatus.ACTIVE)
            throw new AppException(ErrorCode.INVALID_INVENTORY_STATUS);

        if (availableQuantity == null || availableQuantity < requestedQuantity)
            throw new AppException(ErrorCode.PRODUCT_OUT_STOCK);
    }

    private void validateReservedQuantity(
            Integer quantity,
            Integer reservedQuantity,
            Integer requestedQuantity
    ) {

        if (quantity < requestedQuantity || reservedQuantity < requestedQuantity)
            throw new IllegalStateException("Inventory reservation is inconsistent");
    }
}