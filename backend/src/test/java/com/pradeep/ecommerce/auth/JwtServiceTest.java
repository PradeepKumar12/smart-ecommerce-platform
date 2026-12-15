package com.pradeep.ecommerce.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;

import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-characters";

    @Test
    void generatedTokenContainsUserIdentityAndRole() {
        JwtService jwtService = new JwtService(
                SECRET,
                null,
                60);
        User user = new User(
                "Pradeep", "Kumar", "pradeep@example.com",
                "$2a$10$hashed", UserRole.CUSTOMER);

        String token = jwtService.generateToken(user);

        assertEquals("pradeep@example.com", jwtService.getEmail(token));
        assertEquals("CUSTOMER", jwtService.getRole(token));
    }

    @Test
    void expiryUsesMillisecondsAndOverridesLegacyMinutes() {
        JwtService jwtService = new JwtService(SECRET, 120_000L, 1);
        User user = new User("Test", "User", "test@example.com", "hash", UserRole.CUSTOMER);

        io.jsonwebtoken.Claims claims = jwtService.validateToken(jwtService.generateToken(user)).getBody();

        assertEquals(120_000L, claims.getExpiration().getTime() - claims.getIssuedAt().getTime());
    }

    @Test
    void rejectsShortSecretsAndNonPositiveExpiry() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService(null, null, 60));
        assertThrows(IllegalArgumentException.class, () -> new JwtService("short", null, 60));
        assertThrows(IllegalArgumentException.class, () -> new JwtService(SECRET, 0L, 60));
    }

    @Test
    void configuredMillisecondsOverrideLegacyMinutes() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(JwtService.class)
                .withPropertyValues("spring.profiles.active=test", "JWT_EXPIRATION_MS=120000",
                        "JWT_EXPIRATION_MINUTES=1")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    JwtService service = context.getBean(JwtService.class);
                    User user = new User("Test", "User", "test@example.com", "hash", UserRole.CUSTOMER);
                    io.jsonwebtoken.Claims claims = service.validateToken(service.generateToken(user)).getBody();
                    assertEquals(120_000L, claims.getExpiration().getTime() - claims.getIssuedAt().getTime());
                });
    }

    @Test
    void missingSecretPreventsStartup() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(JwtService.class)
                .withBean(PropertySourcesPlaceholderConfigurer.class)
                .withPropertyValues("app.jwt.secret=${missing.phase4.jwt.secret}")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining("Could not resolve placeholder 'missing.phase4.jwt.secret'");
                });
    }
}
