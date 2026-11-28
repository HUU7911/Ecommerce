package com.huumod.ecommerce.cart.entity;

import com.huumod.ecommerce.contract.constant.ProductType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "cart_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_cart_product_option",
                columnNames = {"cart_id", "product_type", "product_id", "option_key"}
        ),
        indexes = @Index(name = "idx_cart_items_cart_id", columnList = "cart_id"))
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    Cart cart;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 20)
    ProductType productType;

    @Column(name = "product_id", nullable = false, length = 36)
    String productId;

    @Column(name = "option_key", nullable = false, length = 512)
    String optionKey;

    @Column(name = "option_type", nullable = false)
    String optionType;

    @Column(name = "option_color")
    String optionColor;

    @Column(name = "product_name", nullable = false)
    String productName;

    @Column(name = "product_image", length = 1000)
    String productImage;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    BigDecimal unitPrice;

    @Column(nullable = false)
    Integer quantity;

    @Column(nullable = false)
    @Builder.Default
    Boolean selected = true;

    @Version
    @Builder.Default
    Long version = 0L;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    Instant updatedAt;

    @Transient
    public BigDecimal getTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}