package com.huumod.inventory.repository;

import com.huumod.contract.constant.ReservationStatus;
import com.huumod.inventory.entity.PhoneReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface PhoneReservationRepository extends JpaRepository<PhoneReservation, String> {

    Optional<PhoneReservation> findByOrderIdAndInventoryId(String orderId, String inventoryId);
    List<PhoneReservation> findAllByOrderId(String orderId);
    List<PhoneReservation> findAllByStatusAndExpiresAtBefore(ReservationStatus status, Instant expiresAt);
}
