package com.recoia.interactionservice.config;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtConfigTest {
    private final JwtConfig config = new JwtConfig();

    @Test
    void buildsADecoderFromABase64SecretOfAtLeast32Bytes() {
        String secret = Base64.getEncoder().encodeToString(new byte[32]);
        assertNotNull(config.jwtDecoder(secret, "recoia-user-service"));
    }

    @Test
    void failsFastOnMissingInvalidOrShortSecret() {
        assertThrows(IllegalStateException.class, () -> config.jwtDecoder("", "recoia-user-service"));
        assertThrows(IllegalArgumentException.class, () -> config.jwtDecoder("%%%", "recoia-user-service"));
        String shortSecret = Base64.getEncoder().encodeToString(new byte[16]);
        assertThrows(IllegalArgumentException.class, () -> config.jwtDecoder(shortSecret, "recoia-user-service"));
    }
}
