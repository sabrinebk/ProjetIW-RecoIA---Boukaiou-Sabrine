package com.recoia.bookservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        // Lire le rôle depuis le claim "role" du JWT
        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtAuthenticationConverter =
                new JwtAuthenticationConverter();

        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        http
            // API REST : pas de session ni de formulaire de connexion
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session ->
                    session.sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS
                    )
            )

            .authorizeHttpRequests(auth -> auth

                // Vérification de santé accessible sans token
                .requestMatchers("/actuator/health").permitAll()

                // Consultation du catalogue accessible sans token
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/books/**",
                        "/api/authors/**",
                        "/api/categories/**"
                ).permitAll()

                // Seul ADMIN peut ajouter un livre
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/books",
                        "/api/books/import",
                        "/api/books/media",
                        "/api/books/*/enrich"
                ).hasRole("ADMIN")

                // Seul ADMIN peut modifier un livre
                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/books/**"
                ).hasRole("ADMIN")

                // Seul ADMIN peut supprimer un livre
                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/books/**"
                ).hasRole("ADMIN")

                // Lecture GraphQL du catalogue accessible sans token
                .requestMatchers(HttpMethod.POST, "/graphql").permitAll()

                .requestMatchers(HttpMethod.POST, "/api/authors/**", "/api/categories/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/authors/**", "/api/categories/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/authors/**", "/api/categories/**").hasRole("ADMIN")

                // Toutes les autres requêtes nécessitent une authentification
                .anyRequest().authenticated()
            )

            // Vérification des tokens JWT
            .oauth2ResourceServer(oauth2 ->
                    oauth2.jwt(jwt ->
                            jwt.jwtAuthenticationConverter(
                                    jwtAuthenticationConverter
                            )
                    )
            );

        return http.build();
    }
}