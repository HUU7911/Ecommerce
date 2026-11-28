package com.huumod.ecommerce.order.entity;

import com.huumod.ecommerce.contract.constant.ProductType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "order_items",
        indexes = @Index(
                name = "idx_order_items_order_id",
                columnList = "order_id"
        )
)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 20)
    ProductType productType;

    @Column(name = "product_id", nullable = false)
    String productId;

    @Column(name = "product_name", nullable = false)
    String productName;

    @Column(name = "product_image", length = 1000)
    String productImage;

    @Column(name = "option_key", nullable = false, length = 512)
    String optionKey;

    @Column(name = "option_type", nullable = false)
    String optionType;

    @Column(name = "option_color")
    String optionColor;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    BigDecimal unitPrice;

    @Column(nullable = false)
    Integer quantity;

    @Column(name = "total_price", nullable = false, precision = 19, scale = 2)
    BigDecimal totalPrice;
}