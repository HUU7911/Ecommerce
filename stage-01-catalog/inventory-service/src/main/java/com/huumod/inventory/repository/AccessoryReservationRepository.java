package com.huumod.inventory.repository;

import com.huumod.contract.constant.ReservationStatus;
import com.huumod.inventory.entity.AccessoryReservation;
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