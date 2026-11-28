package com.huumod.ecommerce.inventory.entity;

import com.huumod.ecommerce.contract.constant.ReservationStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "accessory_reservation",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_accessory_reservation_order_inventory",
                columnNames = {"order_id", "inventory_id"}
        )
)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AccessoryReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_id", nullable = false)
    InventoryAccessory inventory;

    @Column(name = "order_id", nullable = false)
    String orderId;

    @Column(nullable = false)
    Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    ReservationStatus status;

    Instant expiresAt;

    @CreationTimestamp
    Instant createdAt;

    @UpdateTimestamp
    Instant updatedAt;
}