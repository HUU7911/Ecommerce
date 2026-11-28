package com.huumod.ecommerce.order.repository;

import com.huumod.ecommerce.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, String> {

    List<OrderItem> findAllByOrderId(String orderId);

    long countByOrderId(String orderId);
}