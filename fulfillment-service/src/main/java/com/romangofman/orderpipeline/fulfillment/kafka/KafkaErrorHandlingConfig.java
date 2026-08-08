package com.romangofman.orderpipeline.fulfillment.kafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/**
 * Failed messages are retried with exponential backoff. Once attempts are exhausted,
 * the record is published to "<topic>.DLT" instead of blocking the partition forever.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    public DefaultErrorHandler errorHandler(
            KafkaOperations<Object, Object> kafkaOperations,
            MeterRegistry meterRegistry,
            @Value("${fulfillment.retry.initial-interval-ms:500}") long initialIntervalMs,
            @Value("${fulfillment.retry.multiplier:2.0}") double multiplier,
            @Value("${fulfillment.retry.max-interval-ms:5000}") long maxIntervalMs,
            @Value("${fulfillment.retry.max-elapsed-ms:15000}") long maxElapsedMs
    ) {
        Counter dlqCounter = Counter.builder("fulfillment.dlq.total")
                .description("Messages sent to the dead-letter topic after exhausting retries")
                .register(meterRegistry);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaOperations);

        ExponentialBackOff backOff = new ExponentialBackOff(initialIntervalMs, multiplier);
        backOff.setMaxInterval(maxIntervalMs);
        backOff.setMaxElapsedTime(maxElapsedMs);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                (record, exception) -> {
                    log.warn("Retries exhausted for record at offset {} on {}-{}, sending to DLT: {}",
                            record.offset(), record.topic(), record.partition(), exception.getMessage());
                    dlqCounter.increment();
                    recoverer.accept(record, exception);
                },
                backOff
        );

        errorHandler.setRetryListeners((record, ex, deliveryAttempt) ->
                log.info("Retry attempt {} for record at offset {} on {}: {}",
                        deliveryAttempt, record.offset(), record.topic(), ex.getMessage()));

        return errorHandler;
    }
}
