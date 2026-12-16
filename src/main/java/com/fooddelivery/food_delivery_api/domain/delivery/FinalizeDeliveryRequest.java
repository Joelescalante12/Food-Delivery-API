package com.fooddelivery.food_delivery_api.domain.delivery;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record FinalizeDeliveryRequest(
        @NotNull
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        Double longitude,
        @NotNull
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        Double latitude
) {
}
