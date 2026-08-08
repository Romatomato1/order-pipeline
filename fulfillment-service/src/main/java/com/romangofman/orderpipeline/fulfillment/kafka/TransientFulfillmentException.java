package com.romangofman.orderpipeline.fulfillment.kafka;

/**
 * Simulates a transient downstream failure (e.g. inventory service timeout).
 * Retryable: the error handler's backoff will redeliver the record.
 */
public class TransientFulfillmentException extends RuntimeException {

    public TransientFulfillmentException(String message) {
        super(message);
    }
}
