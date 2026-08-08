package com.romangofman.orderpipeline.fulfillment.kafka;

import com.romangofman.orderpipeline.common.OrderPlacedEvent;
import com.romangofman.orderpipeline.common.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderPlacedListener {

    private final FulfillmentProcessingService processingService;

    public OrderPlacedListener(FulfillmentProcessingService processingService) {
        this.processingService = processingService;
    }

    @KafkaListener(topics = Topics.ORDERS_PLACED, groupId = "fulfillment-service")
    public void onOrderPlaced(OrderPlacedEvent event) {
        processingService.process(event);
    }
}
