package com.romangofman.orderpipeline.common;

import java.time.Instant;
import java.util.UUID;

public record OrderFulfilledEvent(
        UUID eventId,
        UUID orderId,
        Instant fulfilledAt
) {
}
