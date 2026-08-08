package com.romangofman.orderpipeline.fulfillment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fulfillments")
public class Fulfillment {

    @Id
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FulfillmentStatus status;

    @Column(nullable = false)
    private Instant fulfilledAt;

    protected Fulfillment() {
    }

    public Fulfillment(UUID orderId, FulfillmentStatus status, Instant fulfilledAt) {
        this.orderId = orderId;
        this.status = status;
        this.fulfilledAt = fulfilledAt;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public FulfillmentStatus getStatus() {
        return status;
    }

    public Instant getFulfilledAt() {
        return fulfilledAt;
    }
}
