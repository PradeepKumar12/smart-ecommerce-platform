package com.pradeep.ecommerce.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    @Test
    void generatedTokenContainsUserIdentityAndRole() {
        JwtService jwtService = new JwtService(
                "test-secret-key-that-is-at-least-32-characters",
                60);
        User user = new User(
                "Pradeep", "Kumar", "pradeep@example.com",
                "$2a$10$hashed", UserRole.CUSTOMER);

        String token = jwtService.generateToken(user);

        assertEquals("pradeep@example.com", jwtService.getEmail(token));
        assertEquals("CUSTOMER", jwtService.getRole(token));
    }
}
