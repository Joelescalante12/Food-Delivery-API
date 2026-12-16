package com.fooddelivery.food_delivery_api.infra.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordConfigTest {

    @Test
    void passwordEncoderStoresAValidBcryptHash() {
        var encoder = new PasswordConfig().passwordEncoder();
        String password = "secret-password";
        String hash = encoder.encode(password);

        assertTrue(hash.startsWith("$2"));
        assertTrue(encoder.matches(password, hash));
    }
}
