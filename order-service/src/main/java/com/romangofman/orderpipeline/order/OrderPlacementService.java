package com.romangofman.orderpipeline.order;

import com.romangofman.orderpipeline.common.OrderPlacedEvent;
import com.romangofman.orderpipeline.order.domain.Order;
import com.romangofman.orderpipeline.order.domain.OrderRepository;
import com.romangofman.orderpipeline.order.domain.OrderStatus;
import com.romangofman.orderpipeline.order.kafka.OrderEventPublisher;
import com.romangofman.orderpipeline.order.web.PlaceOrderRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class OrderPlacementService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;
    private final Counter ordersPlacedCounter;

    public OrderPlacementService(OrderRepository orderRepository, OrderEventPublisher eventPublisher, MeterRegistry meterRegistry) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.ordersPlacedCounter = Counter.builder("orders.placed.total")
                .description("Total number of orders placed")
                .register(meterRegistry);
    }

    @Transactional
    public Order placeOrder(PlaceOrderRequest request) {
        Instant now = Instant.now();
        Order order = new Order(
                UUID.randomUUID(),
                request.customerId(),
                request.sku(),
                request.quantity(),
                request.amountCents(),
                OrderStatus.PLACED,
                now
        );
        orderRepository.save(order);
        ordersPlacedCounter.increment();

        // Published after the DB commit would normally go through an outbox table;
        // for this demo we publish directly and accept the small dual-write window.
        eventPublisher.publishOrderPlaced(new OrderPlacedEvent(
                UUID.randomUUID(),
                order.getId(),
                order.getCustomerId(),
                order.getSku(),
                order.getQuantity(),
                order.getAmountCents(),
                now
        ));

        return order;
    }
}
