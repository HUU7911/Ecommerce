package com.huumod.inventory.entity;

import com.huumod.contract.constant.InventoryTransactionType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "phone_inventory_transaction")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PhoneInventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    InventoryPhone inventory;

    String orderId;

    @Enumerated(EnumType.STRING)
    InventoryTransactionType transactionType;

    Integer quantityBefore;
    Integer quantityChanged;
    Integer quantityAfter;

    Integer reservedBefore;
    Integer reservedAfter;

    String reason;
    String createdBy;

    @CreationTimestamp
    Instant createdAt;
}
