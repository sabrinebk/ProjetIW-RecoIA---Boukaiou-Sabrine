
package com.recoia.userservice.dto;

import com.recoia.userservice.enums.UserRole;

public class AuthResponse {

    private String accessToken;
    private String tokenType;
    private Long userId;
    private String email;
    private UserRole role;

    public AuthResponse() {
    }

    public AuthResponse(
            String accessToken,
            Long userId,
            String email,
            UserRole role) {

        this.accessToken = accessToken;
        this.tokenType = "Bearer";
        this.userId = userId;
        this.email = email;
        this.role = role;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }
}