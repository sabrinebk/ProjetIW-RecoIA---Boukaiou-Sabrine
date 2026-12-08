package com.recoia.userservice.repository;

import com.recoia.userservice.entity.UserInterest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserInterestRepository
        extends JpaRepository<UserInterest, Long> {

    // Find all interests belonging to a user
    List<UserInterest> findAllByUser_UserId(Long userId);

    // Count the interests of a user
    long countByUser_UserId(Long userId);

    // Check whether an interest already exists for a user
    boolean existsByUser_UserIdAndLabelIgnoreCase(
        Long userId,
        String label
    );

}