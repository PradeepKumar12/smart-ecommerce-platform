package com.pradeep.ecommerce.admin;

import java.time.LocalDateTime;

import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRole;

public class AdminUserResponse {
    private final Long id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final UserRole role;
    private final Boolean enabled;
    private final LocalDateTime createdAt;

    public AdminUserResponse(User user) {
        id = user.getId();
        firstName = user.getFirstName();
        lastName = user.getLastName();
        email = user.getEmail();
        role = user.getRole();
        enabled = Boolean.TRUE.equals(user.getEnabled());
        createdAt = user.getCreatedAt();
    }

    public Long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public UserRole getRole() { return role; }
    public Boolean getEnabled() { return enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
