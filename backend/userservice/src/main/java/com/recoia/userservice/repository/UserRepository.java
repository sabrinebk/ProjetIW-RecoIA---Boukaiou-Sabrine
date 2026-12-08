package com.recoia.userservice.repository;

import com.recoia.userservice.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository
        extends JpaRepository<User, Long> {

    // Find a user using their email
    Optional<User> findByEmailIgnoreCase(String email);

    // Check if an email already exists
    boolean existsByEmailIgnoreCase(String email);

}