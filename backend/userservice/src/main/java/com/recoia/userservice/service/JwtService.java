
package com.recoia.userservice.service;

import com.recoia.userservice.entity.User;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;

    private final String issuer;

    private final long expiration;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${recoia.security.jwt.issuer}") String issuer,
            @Value("${recoia.security.jwt.expiration}") long expiration) {

        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.expiration = expiration;
    }

    /**
     * Generate a JWT token for an authenticated user.
     *
     * @param user authenticated user
     * @return signed JWT access token
     */
    public String generateToken(User user) {

        Instant now = Instant.now();

        // Token expiration date
        Instant expiresAt = now.plusMillis(expiration);

        // Build JWT claims
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getEmail())

                // User information
                .claim("userId", user.getUserId())
                .claim("role", user.getRole().name())

                .build();

        // Encode and sign the JWT using HS256
        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        org.springframework.security.oauth2.jwt.JwsHeader
                                .with(MacAlgorithm.HS256)
                                .build(),
                        claims
                )
        ).getTokenValue();
    }
}