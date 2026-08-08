package com.romangofman.orderpipeline.common;

import java.time.Instant;
import java.util.UUID;

public record OrderPlacedEvent(
        UUID eventId,
        UUID orderId,
        String customerId,
        String sku,
        int quantity,
        long amountCents,
        Instant placedAt
) {
}
