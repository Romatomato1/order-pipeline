package com.romangofman.orderpipeline.order.kafka;

import com.romangofman.orderpipeline.common.OrderPlacedEvent;
import com.romangofman.orderpipeline.common.Topics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishOrderPlaced(OrderPlacedEvent event) {
        // Key by orderId so all events for the same order land on the same partition,
        // preserving per-order ordering.
        kafkaTemplate.send(Topics.ORDERS_PLACED, event.orderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish OrderPlacedEvent for order {}", event.orderId(), ex);
                    } else {
                        log.info("Published OrderPlacedEvent for order {} to partition {}",
                                event.orderId(), result.getRecordMetadata().partition());
                    }
                });
    }
}
