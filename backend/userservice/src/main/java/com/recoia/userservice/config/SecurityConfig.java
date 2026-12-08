
package com.recoia.userservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                // Inscription et connexion accessibles sans authentification
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/users/register",
                    "/api/users/login"
                ).permitAll()

                // Vérification de santé
                .requestMatchers("/actuator/health").permitAll()

                // Chaque utilisateur connecté peut gérer son propre profil
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/users/me"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/users/me"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/users/me"
                ).authenticated()

                // Liste des utilisateurs : ADMIN uniquement
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/users"
                ).hasRole("ADMIN")

                // Consultation d'un utilisateur par ID : ADMIN uniquement
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/users/*"
                ).hasRole("ADMIN")

                // Suppression d'un utilisateur par ID : ADMIN uniquement
                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/users/*"
                ).hasRole("ADMIN")

                // Tout le reste est protégé
                .anyRequest().authenticated()
            )

            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter()
                    )
                )
            );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        // Lire le claim "role" du JWT
        authoritiesConverter.setAuthoritiesClaimName("role");

        // ADMIN devient ROLE_ADMIN
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return converter;
    }
}