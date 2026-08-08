package com.romangofman.orderpipeline.order.web;

import com.romangofman.orderpipeline.order.domain.Order;
import com.romangofman.orderpipeline.order.domain.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String customerId,
        String sku,
        int quantity,
        long amountCents,
        OrderStatus status,
        Instant placedAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getSku(),
                order.getQuantity(),
                order.getAmountCents(),
                order.getStatus(),
                order.getPlacedAt()
        );
    }
}
