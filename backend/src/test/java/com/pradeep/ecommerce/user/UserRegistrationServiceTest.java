package com.pradeep.ecommerce.user;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import com.pradeep.ecommerce.exception.DuplicateEmailException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class UserRegistrationServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Test
    void translatesIntegrityConflictWhenEmailExistsAfterRollback() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setEmail(" Test@Example.com ");
        when(userService.register(request)).thenThrow(
                new DataIntegrityViolationException("constraint", new SQLException("duplicate", "23505")));
        when(userRepository.existsByEmailIgnoreCase("Test@Example.com")).thenReturn(true);

        UserRegistrationService service = new UserRegistrationService(userService, userRepository);

        assertThrows(DuplicateEmailException.class, () -> service.register(request));
    }

    @Test
    void preservesUnrelatedIntegrityFailures() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setEmail("test@example.com");
        DataIntegrityViolationException failure = new DataIntegrityViolationException(
                "constraint", new SQLException("duplicate", "23505"));
        when(userService.register(request)).thenThrow(failure);
        when(userRepository.existsByEmailIgnoreCase("test@example.com")).thenReturn(false);

        UserRegistrationService service = new UserRegistrationService(userService, userRepository);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> service.register(request)));
    }

    @Test
    void preservesNonUniqueConstraintFailures() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setEmail("test@example.com");
        DataIntegrityViolationException failure = new DataIntegrityViolationException(
                "constraint", new SQLException("not null", "23502"));
        when(userService.register(request)).thenThrow(failure);

        UserRegistrationService service = new UserRegistrationService(userService, userRepository);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> service.register(request)));
    }

    @Test
    void recognizesMysqlDuplicateKey() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setEmail("test@example.com");
        when(userService.register(request)).thenThrow(
                new DataIntegrityViolationException("constraint", new SQLException("duplicate", "23000", 1062)));
        when(userRepository.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);

        UserRegistrationService service = new UserRegistrationService(userService, userRepository);

        assertThrows(DuplicateEmailException.class, () -> service.register(request));
    }
}
