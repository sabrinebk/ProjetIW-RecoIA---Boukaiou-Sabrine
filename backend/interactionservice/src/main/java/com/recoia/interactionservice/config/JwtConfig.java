package com.recoia.interactionservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {
    @Bean
    JwtDecoder jwtDecoder(
            @Value("${recoia.security.jwt.secret}") String secret,
            @Value("${recoia.security.jwt.issuer:recoia-user-service}") String issuer) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Set RECOIA_JWT_SECRET to the same Base64 secret used by User Service.");
        }

        final byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("RECOIA_JWT_SECRET must be a valid Base64 value.", ex);
        }
        if (decoded.length < 32) {
            throw new IllegalArgumentException("The decoded JWT secret must contain at least 32 bytes.");
        }

        var key = new SecretKeySpec(decoded, "HmacSHA256");
        var decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }
}
