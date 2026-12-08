
package com.recoia.userservice.controller;

import com.recoia.userservice.dto.AuthResponse;
import com.recoia.userservice.dto.LoginRequest;
import com.recoia.userservice.dto.RegisterRequest;
import com.recoia.userservice.dto.UserResponse;
import com.recoia.userservice.dto.UpdateProfileRequest;

import com.recoia.userservice.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // 1. Register a new student
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse response = userService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> loginUser(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = userService.loginUser(request);

        return ResponseEntity.ok(response);
    }

    // 3. Get current authenticated user's profile
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @AuthenticationPrincipal Jwt jwt) {

        UserResponse response =
                userService.getCurrentUser(jwt.getSubject());

        return ResponseEntity.ok(response);
    }

    // 4. Update current authenticated user's profile
    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest request) {

        UserResponse updatedUser =
                userService.updateCurrentUser(jwt.getSubject(), request);

        return ResponseEntity.ok(updatedUser);
    }

    // 5. Delete current authenticated user's account
    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMyAccount(
            @AuthenticationPrincipal Jwt jwt) {

        userService.deleteCurrentUser(jwt.getSubject());

        return ResponseEntity.noContent().build();
    }

    // 6. ADMIN: Get all users
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        List<UserResponse> users = userService.getAllUsers();

        return ResponseEntity.ok(users);
    }

    // 7. ADMIN: Get a user by ID
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long userId) {

        UserResponse response = userService.getUserById(userId);

        return ResponseEntity.ok(response);
    }

    // 8. ADMIN: Delete a user by ID
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUserById(
            @PathVariable Long userId) {

        userService.deleteUserById(userId);

        return ResponseEntity.noContent().build();
    }
}