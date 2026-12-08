package com.recoia.bookservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;

@Configuration
public class JwtConfig {

    @Value("${recoia.security.jwt.secret}")
    private String jwtSecret;

    @Value("${recoia.security.jwt.issuer}")
    private String jwtIssuer;

    @Bean
    public JwtDecoder jwtDecoder() {

        // Décoder le secret encodé en Base64
        byte[] keyBytes = Base64.getDecoder().decode(jwtSecret);

        // HS256 exige une clé d'au moins 256 bits (32 octets)
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "Le secret JWT doit contenir au moins 32 octets."
            );
        }

        SecretKey secretKey = new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Vérifier la signature, la date d'expiration et l'émetteur
        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(jwtIssuer)
        );

        return decoder;
    }
}