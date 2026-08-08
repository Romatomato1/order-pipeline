package com.romangofman.orderpipeline.fulfillment.kafka;

import com.romangofman.orderpipeline.common.OrderFulfilledEvent;
import com.romangofman.orderpipeline.common.OrderPlacedEvent;
import com.romangofman.orderpipeline.common.Topics;
import com.romangofman.orderpipeline.fulfillment.domain.Fulfillment;
import com.romangofman.orderpipeline.fulfillment.domain.FulfillmentRepository;
import com.romangofman.orderpipeline.fulfillment.domain.FulfillmentStatus;
import com.romangofman.orderpipeline.fulfillment.domain.ProcessedEvent;
import com.romangofman.orderpipeline.fulfillment.domain.ProcessedEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class FulfillmentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(FulfillmentProcessingService.class);

    private final ProcessedEventRepository processedEventRepository;
    private final FulfillmentRepository fulfillmentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final double failureRate;
    private final Counter succeededCounter;
    private final Counter transientFailureCounter;
    private final Counter deduplicatedCounter;

    public FulfillmentProcessingService(
            ProcessedEventRepository processedEventRepository,
            FulfillmentRepository fulfillmentRepository,
            KafkaTemplate<String, Object> kafkaTemplate,
            MeterRegistry meterRegistry,
            @Value("${fulfillment.failure-rate:0.3}") double failureRate
    ) {
        this.processedEventRepository = processedEventRepository;
        this.fulfillmentRepository = fulfillmentRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.failureRate = failureRate;
        this.succeededCounter = Counter.builder("fulfillment.processed.total")
                .tag("outcome", "succeeded")
                .description("Orders successfully fulfilled")
                .register(meterRegistry);
        this.transientFailureCounter = Counter.builder("fulfillment.processed.total")
                .tag("outcome", "transient_failure")
                .description("Simulated transient fulfillment failures (retried)")
                .register(meterRegistry);
        this.deduplicatedCounter = Counter.builder("fulfillment.processed.total")
                .tag("outcome", "deduplicated")
                .description("Redelivered events skipped because they were already processed")
                .register(meterRegistry);
    }

    /**
     * @return true if the event was already processed and this delivery was skipped.
     */
    @Transactional
    public boolean process(OrderPlacedEvent event) {
        if (processedEventRepository.existsById(event.eventId())) {
            log.info("Skipping already-processed event {} for order {}", event.eventId(), event.orderId());
            deduplicatedCounter.increment();
            return true;
        }

        simulateTransientFailure(event);

        Instant now = Instant.now();
        fulfillmentRepository.save(new Fulfillment(event.orderId(), FulfillmentStatus.FULFILLED, now));
        processedEventRepository.save(new ProcessedEvent(event.eventId(), now));
        succeededCounter.increment();

        kafkaTemplate.send(Topics.ORDERS_FULFILLED, event.orderId().toString(),
                new OrderFulfilledEvent(UUID.randomUUID(), event.orderId(), now));

        log.info("Fulfilled order {}", event.orderId());
        return false;
    }

    private void simulateTransientFailure(OrderPlacedEvent event) {
        if (ThreadLocalRandom.current().nextDouble() < failureRate) {
            transientFailureCounter.increment();
            throw new TransientFulfillmentException(
                    "Simulated downstream failure fulfilling order " + event.orderId());
        }
    }
}
