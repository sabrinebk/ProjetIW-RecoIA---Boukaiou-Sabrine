package com.recoia.userservice.entity;

import com.recoia.userservice.enums.UserRole;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    // Primary key
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    // First name
    @Column(name = "first_name", nullable = false, length = 255)
    private String firstName;

    // Last name
    @Column(name = "last_name", nullable = false, length = 255)
    private String lastName;

    // Email (must be unique)
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    // Hashed password
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    // User role
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role = UserRole.STUDENT;

    // Academic study track
    @Column(name = "study_track", length = 255)
    private String studyTrack;

    // Preferred language
    @Column(name = "preferred_language", length = 50)
    private String preferredLanguage;

    // Account creation date
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // One user can have several interests
    @OneToMany(
        mappedBy = "user",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<UserInterest> interests = new ArrayList<>();

    // Default constructor required by JPA
    public User() {
    }

    // Set creation date automatically before insertion
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    // Add an interest to the user
    public void addInterest(UserInterest interest) {
        if (interest == null) {
            return;
        }

        interests.add(interest);
        interest.setUser(this);
    }

    // Remove an interest from the user
    public void removeInterest(UserInterest interest) {
        if (interests.remove(interest)) {
            interest.setUser(null);
        }
    }

    // Getters and Setters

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

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<UserInterest> getInterests() {
        return interests;
    }

    public void setInterests(List<UserInterest> interests) {
        this.interests.clear();

        if (interests != null) {
            for (UserInterest interest : interests) {
                addInterest(interest);
            }
        }
    }
}