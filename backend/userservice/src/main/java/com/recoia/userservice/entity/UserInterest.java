package com.recoia.userservice.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "user_interests",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_user_interest",
            columnNames = {"user_id", "label"}
        )
    }
)
public class UserInterest {

    // Primary key
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "userinterest_id")
    private Long userInterestId;

    // Interest label
    @Column(nullable = false, length = 150)
    private String label;

    // Many interests belong to one user
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Default constructor
    public UserInterest() {
    }

    // Constructor with label
    public UserInterest(String label) {
        this.label = label;
    }

    // Getters and Setters

    public Long getUserInterestId() {
        return userInterestId;
    }

    public void setUserInterestId(Long userInterestId) {
        this.userInterestId = userInterestId;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}