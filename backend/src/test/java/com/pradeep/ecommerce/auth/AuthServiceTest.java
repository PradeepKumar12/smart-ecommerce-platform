package com.pradeep.ecommerce.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.pradeep.ecommerce.exception.InvalidCredentialsException;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRegistrationService;
import com.pradeep.ecommerce.user.UserRole;
import com.pradeep.ecommerce.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserService userService;

    @Mock
    private UserRegistrationService userRegistrationService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository, userService, userRegistrationService, passwordEncoder, jwtService);
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        User user = new User(
                "Pradeep", "Kumar", "pradeep@example.com",
                "$2a$10$hashed", UserRole.CUSTOMER);
        LoginRequest request = new LoginRequest();
        request.setEmail("Pradeep@example.com");
        request.setPassword("Password123");

        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "$2a$10$hashed")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("signed-token");

        AuthResponse response = authService.login(request);

        assertEquals("signed-token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals("pradeep@example.com", response.getEmail());
        assertEquals(UserRole.CUSTOMER, response.getRole());
    }

    @Test
    void loginRejectsUnknownEmail() {
        LoginRequest request = new LoginRequest();
        request.setEmail("missing@example.com");
        request.setPassword("Password123");
        when(userRepository.findByEmailIgnoreCase("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User(
                "Pradeep", "Kumar", "pradeep@example.com",
                "$2a$10$hashed", UserRole.CUSTOMER);
        LoginRequest request = new LoginRequest();
        request.setEmail("pradeep@example.com");
        request.setPassword("WrongPassword");
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword", "$2a$10$hashed")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }
}
