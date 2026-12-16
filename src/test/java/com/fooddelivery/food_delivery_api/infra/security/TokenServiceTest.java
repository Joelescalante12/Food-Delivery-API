package com.fooddelivery.food_delivery_api.infra.security;

import com.fooddelivery.food_delivery_api.domain.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TokenServiceTest {

    @Test
    void usesSharedUserEmailAsTokenSubject() {
        var tokenService = new TokenService();
        ReflectionTestUtils.setField(tokenService, "secret", "a-test-secret-with-enough-length");
        var user = new User("account@example.com", "555-0100", "$2a$hash");

        var token = tokenService.generateToken(user);

        assertEquals("account@example.com", tokenService.getSubject(token));
    }
}
