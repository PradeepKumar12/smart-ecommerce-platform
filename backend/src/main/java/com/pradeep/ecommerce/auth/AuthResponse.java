package com.pradeep.ecommerce.auth;

import com.pradeep.ecommerce.user.UserRole;

public class AuthResponse {

    private final String token;
    private final String tokenType;
    private final String email;
    private final UserRole role;

    public AuthResponse(String token, String email, UserRole role) {
        this.token = token;
        this.tokenType = "Bearer";
        this.email = email;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }
}
