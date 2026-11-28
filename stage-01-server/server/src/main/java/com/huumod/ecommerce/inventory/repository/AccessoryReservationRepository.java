package com.huumod.ecommerce.inventory.repository;

import com.huumod.ecommerce.contract.constant.ReservationStatus;
import com.huumod.ecommerce.inventory.entity.AccessoryReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccessoryReservationRepository
        extends JpaRepository<AccessoryReservation, String> {

    Optional<AccessoryReservation> findByOrderIdAndInventoryId(String orderId, String inventoryId);

    List<AccessoryReservation> findAllByOrderId(String orderId);

    List<AccessoryReservation> findAllByStatusAndExpiresAtBefore(ReservationStatus status, Instant expiresAt);
}