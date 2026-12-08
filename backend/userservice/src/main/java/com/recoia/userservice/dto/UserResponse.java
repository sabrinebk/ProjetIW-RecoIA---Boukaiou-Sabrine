
package com.recoia.userservice.dto;

import com.recoia.userservice.enums.UserRole;

import java.time.LocalDateTime;
import java.util.List;

public class UserResponse {

    private Long userId;
    private String firstName;
    private String lastName;
    private String email;
    private UserRole role;
    private String studyTrack;
    private String preferredLanguage;
    private List<String> interests;
    private LocalDateTime createdAt;

    public UserResponse() {
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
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

    public String getStudyTrack() {
        return studyTrack;
    }

    public void setStudyTrack(String studyTrack) {
        this.studyTrack = studyTrack;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public void setPreferredLanguage(String preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }

    public List<String> getInterests() {
        return interests;
    }

    public void setInterests(List<String> interests) {
        this.interests = interests;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}