package com.fooddelivery.food_delivery_api.domain.driver;

import com.fooddelivery.food_delivery_api.domain.address.MapboxCoordinates;

public record NotityDriverEvent(MapboxCoordinates coordinates, String restaurantName) {
}
