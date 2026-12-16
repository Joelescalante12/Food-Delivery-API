package com.fooddelivery.food_delivery_api.domain.delivery;

public record DeliveryResponse( Long deliveryId,
                                Long orderId,
                                String pickupAddress,
                                String deliveryAddress,
                                String status) {
}
