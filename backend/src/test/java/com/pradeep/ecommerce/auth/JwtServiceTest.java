package com.pradeep.ecommerce.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRole;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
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
    void rejectsTokensSignedWithAnAlgorithmOtherThanHs256() {
        String longSecret = "0123456789".repeat(7);
        byte[] keyBytes = longSecret.getBytes(StandardCharsets.UTF_8);
        JwtService jwtService = new JwtService(longSecret, 120_000L, 2);
        long now = System.currentTimeMillis();
        String token = Jwts.builder()
                .setSubject("test@example.com")
                .claim("role", "CUSTOMER")
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + 60_000))
                .signWith(Keys.hmacShaKeyFor(keyBytes), SignatureAlgorithm.HS512)
                .compact();

        assertThrows(UnsupportedJwtException.class, () -> jwtService.validateToken(token));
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
