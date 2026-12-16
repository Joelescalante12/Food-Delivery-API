package com.fooddelivery.food_delivery_api.domain.driver;
import org.locationtech.jts.geom.Point;

public record LocateDriverNearbyEvent(Long orderId, Long restaurantId) {
}
