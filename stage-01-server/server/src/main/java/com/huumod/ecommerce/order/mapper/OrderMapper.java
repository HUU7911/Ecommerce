package com.huumod.ecommerce.order.mapper;

import com.huumod.ecommerce.order.dto.response.OrderItemResponse;
import com.huumod.ecommerce.order.dto.response.OrderResponse;
import com.huumod.ecommerce.order.dto.response.OrderStatusHistoryResponse;
import com.huumod.ecommerce.order.dto.response.OrderSummaryResponse;
import com.huumod.ecommerce.order.entity.Order;
import com.huumod.ecommerce.order.entity.OrderItem;
import com.huumod.ecommerce.order.entity.OrderStatusHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(source = "statusHistories", target = "history")
    OrderResponse toResponse(Order order);

    OrderItemResponse toItemResponse(OrderItem item);

    OrderStatusHistoryResponse toHistoryResponse(OrderStatusHistory history);

    @Mapping(
            target = "itemCount",
            expression = "java(order.getItems().stream().mapToInt(com.huumod.ecommerce.order.entity.OrderItem::getQuantity).sum())"
    )
    OrderSummaryResponse toSummaryResponse(Order order);
}