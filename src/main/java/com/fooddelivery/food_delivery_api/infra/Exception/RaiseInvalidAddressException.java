package com.fooddelivery.food_delivery_api.infra.Exception;

public class RaiseInvalidAddressException extends RuntimeException {
    public RaiseInvalidAddressException(String message) {
        super(message);
    }
}
