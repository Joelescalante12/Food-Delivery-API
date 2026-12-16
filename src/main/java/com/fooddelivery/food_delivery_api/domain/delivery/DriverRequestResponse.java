package com.fooddelivery.food_delivery_api.domain.delivery;

public record DriverRequestResponse(
        Long offerId,
        Long deliveryId,
        Long orderId,
        String pickupAddress,
        String deliveryAddress,
        String status) {
}
