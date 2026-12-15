package com.pradeep.ecommerce.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.pradeep.ecommerce.exception.DuplicateEmailException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserMapper userMapper;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userMapper = new UserMapper();
        userService = new UserService(userRepository, userMapper, passwordEncoder);
    }

    @Test
    void registerHashesPasswordAndCreatesCustomer() {
        RegisterUserRequest request = request(
                "Pradeep", "Kumar", "Pradeep@example.com", "Password123!");
        User saved = new User(
                "Pradeep", "Kumar", "pradeep@example.com",
                "$2a$10$hashed", UserRole.CUSTOMER);

        when(userRepository.existsByEmailIgnoreCase("pradeep@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserResponse response = userService.register(request);

        assertEquals("pradeep@example.com", response.getEmail());
        assertEquals(UserRole.CUSTOMER, response.getRole());
        verify(passwordEncoder).encode("Password123!");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterUserRequest request = request(
                "Pradeep", "Kumar", "test@example.com", "Password123!");
        when(userRepository.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.register(request));
        verify(passwordEncoder, never()).encode(any(CharSequence.class));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void findByIdReturnsNotFoundException() {
        when(userRepository.findByIdAndEmailIgnoreCase(99L, "pradeep@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> userService.findById(99L, "pradeep@example.com"));
    }

    private RegisterUserRequest request(String firstName, String lastName,
                                        String email, String password) {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}
