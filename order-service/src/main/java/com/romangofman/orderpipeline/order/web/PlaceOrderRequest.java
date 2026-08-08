package com.romangofman.orderpipeline.order.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PlaceOrderRequest(
        @NotBlank String customerId,
        @NotBlank String sku,
        @Min(1) int quantity,
        @Positive long amountCents
) {
}
