package com.pradeep.ecommerce.user;

import java.sql.SQLException;

import com.pradeep.ecommerce.exception.DuplicateEmailException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class UserRegistrationService {

    private final UserService userService;
    private final UserRepository userRepository;

    public UserRegistrationService(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    public UserResponse register(RegisterUserRequest request) {
        try {
            return userService.register(request);
        } catch (DataIntegrityViolationException exception) {
            // UserService's transaction has rolled back before this lookup.
            String email = request.getEmail().trim();
            if (isDuplicateKey(exception) && userRepository.existsByEmailIgnoreCase(email)) {
                throw new DuplicateEmailException(email);
            }
            throw exception;
        }
    }

    private boolean isDuplicateKey(DataIntegrityViolationException exception) {
        Throwable cause = exception.getMostSpecificCause();
        if (!(cause instanceof SQLException)) {
            return false;
        }
        SQLException sqlException = (SQLException) cause;
        return "23505".equals(sqlException.getSQLState())
                || ("23000".equals(sqlException.getSQLState()) && sqlException.getErrorCode() == 1062);
    }
}
