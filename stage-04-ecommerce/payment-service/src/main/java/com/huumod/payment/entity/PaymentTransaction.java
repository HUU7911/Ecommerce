package com.huumod.payment.entity;

import com.huumod.payment.enums.TransactionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_transactions", indexes = {
        @Index(name = "idx_transaction_payment", columnList = "payment_id")
}, uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_provider_transaction",
                columnNames = {"provider", "provider_transaction_id"}
        )
})
@Getter
@Setter
@NoArgsConstructor
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Column(nullable = false, length = 30)
    private String provider;

    @Column(name = "provider_transaction_id", nullable = false, length = 150)
    private String providerTransactionId;

    @Column(name = "bank_reference", length = 150)
    private String bankReference;

    @Column(name = "bank_code", length = 30)
    private String bankCode;

    @Column(name = "bank_account", length = 50)
    private String bankAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "transfer_content", columnDefinition = "TEXT")
    private String transferContent;

    @Column(name = "transaction_time")
    private Instant transactionTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransactionStatus status = TransactionStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}