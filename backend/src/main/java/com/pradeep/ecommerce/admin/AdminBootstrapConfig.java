package com.pradeep.ecommerce.admin;

import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrapConfig {

    @Bean
    public ApplicationRunner adminBootstrapRunner(Environment environment,
                                                   UserRepository userRepository,
                                                   PasswordEncoder passwordEncoder) {
        return (ApplicationArguments arguments) -> {
            String email = environment.getProperty("ADMIN_EMAIL");
            String password = environment.getProperty("ADMIN_PASSWORD");
            if (email == null || email.trim().isEmpty()
                    || password == null || password.isEmpty()) {
                return;
            }
            if (userRepository.findByRole(UserRole.ADMIN,
                    org.springframework.data.domain.PageRequest.of(0, 1)).hasContent()) {
                return;
            }
            String normalizedEmail = email.trim().toLowerCase();
            if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                return;
            }
            String firstName = "Platform";
            String lastName = "Admin";
            User admin = new User(
                    firstName,
                    lastName,
                    normalizedEmail,
                    passwordEncoder.encode(password),
                    UserRole.ADMIN);
            userRepository.save(admin);
        };
    }
}
