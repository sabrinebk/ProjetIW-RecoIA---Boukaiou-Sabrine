package com.recoia.userservice.service;

import com.recoia.userservice.exception.EmailAlreadyExistsException;
import com.recoia.userservice.exception.InvalidCredentialsException;

import com.recoia.userservice.dto.AuthResponse;
import com.recoia.userservice.dto.LoginRequest;
import com.recoia.userservice.dto.RegisterRequest;
import com.recoia.userservice.dto.UpdateProfileRequest;
import com.recoia.userservice.dto.UserResponse;

import com.recoia.userservice.entity.User;
import com.recoia.userservice.entity.UserInterest;

import com.recoia.userservice.enums.UserRole;
import com.recoia.userservice.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder, JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse registerUser(RegisterRequest request) {

        // 1. Normaliser l'adresse e-mail
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        // 2. Vérifier si l'e-mail existe déjà
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException(
                "This email is already registered."
            );
        }

        // 3. Créer l'utilisateur
        User user = new User();

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);

        // 4. Hacher le mot de passe
        user.setPasswordHash(
            passwordEncoder.encode(request.getPassword())
        );

        // 5. Définir le rôle par défaut
        user.setRole(UserRole.STUDENT);

        // 6. Enregistrer les informations du profil
        user.setStudyTrack(request.getStudyTrack());
        user.setPreferredLanguage(request.getPreferredLanguage());

        // 7. Ajouter les centres d'intérêt
        if (request.getInterests() != null) {

            List<String> interests = request.getInterests();

            interests.stream()
                .filter(interest -> interest != null)
                .map(String::trim)
                .filter(interest -> !interest.isEmpty())
                .distinct()
                .forEach(interest ->
                    user.addInterest(new UserInterest(interest))
                );
        }

        // 8. Sauvegarder l'utilisateur et ses intérêts
        User savedUser = userRepository.save(user);

        // 9. Transformer l'entité en DTO
        return mapToUserResponse(savedUser);
    }

    private UserResponse mapToUserResponse(User user) {

        UserResponse response = new UserResponse();

        response.setUserId(user.getUserId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        response.setStudyTrack(user.getStudyTrack());
        response.setPreferredLanguage(user.getPreferredLanguage());

        List<String> interests = user.getInterests()
            .stream()
            .map(UserInterest -> UserInterest.getLabel())
            .toList();

        response.setInterests(interests);
        response.setCreatedAt(user.getCreatedAt());

        return response;
    }

    @Transactional(readOnly = true)
    public AuthResponse loginUser(LoginRequest request) {
    
        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);
    
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                    new InvalidCredentialsException(
                        "Invalid email or password."
                    )
                );
            
        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash())) {
                
            throw new InvalidCredentialsException(
                "Invalid email or password."
            );
        }
    
        String token = jwtService.generateToken(user);
    
        return new AuthResponse(
            token,
            user.getUserId(),
            user.getEmail(),
            user.getRole()
        );
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                    new IllegalArgumentException("User not found")
                );

        return mapToUserResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                    new IllegalArgumentException("User not found")
                );

        return mapToUserResponse(user);
    }


    @Transactional
    public UserResponse updateCurrentUser(
            String email,
            UpdateProfileRequest request) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setStudyTrack(request.getStudyTrack().trim());
        user.setPreferredLanguage(request.getPreferredLanguage().trim());

        // Nettoyer et dédupliquer les centres d'intérêt
        List<String> interests = request.getInterests()
                .stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();

        if (interests.size() < 2 || interests.size() > 5) {
            throw new IllegalArgumentException(
                    "Vous devez avoir entre 2 et 5 centres d'intérêt distincts");
        }

        // Remplacer les anciens centres d'intérêt
        user.getInterests().clear();

        for (String interest : interests) {
            user.addInterest(new UserInterest(interest));
        }

        User updatedUser = userRepository.save(user);

        return mapToUserResponse(updatedUser);
    }


    @Transactional
    public void deleteCurrentUser(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        userRepository.delete(user);
    }


    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
    
        return userRepository.findAll()
                .stream()
                .map(this::mapToUserResponse)
                .toList();
    }
    
    
    @Transactional
    public void deleteUserById(Long userId) {
    
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found with ID: " + userId
                        )
                );
            
        userRepository.delete(user);
    }

}