package com.recoia.interactionservice.service;

import com.recoia.interactionservice.exception.UnauthorizedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CurrentUserServiceTest {
    private final CurrentUserService currentUser = new CurrentUserService();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticateWith(Jwt.Builder builder) {
        Jwt jwt = builder.header("alg", "HS256").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test
    void readsTheNumericUserIdClaimNotTheEmailSubject() {
        authenticateWith(Jwt.withTokenValue("t").subject("etudiant1@recoia.dz").claim("userId", 42L));
        assertEquals(42L, currentUser.requireUserId());
    }

    @Test
    void acceptsAnIntegerClaim() {
        authenticateWith(Jwt.withTokenValue("t").subject("a@b.dz").claim("userId", 7));
        assertEquals(7L, currentUser.requireUserId());
    }

    @Test
    void rejectsATokenWithoutUserIdEvenIfSubjectIsNumeric() {
        authenticateWith(Jwt.withTokenValue("t").subject("12").claim("role", "STUDENT"));
        assertThrows(UnauthorizedException.class, currentUser::requireUserId);
    }

    @Test
    void rejectsNonPositiveOrNonNumericUserId() {
        authenticateWith(Jwt.withTokenValue("t").subject("a@b.dz").claim("userId", 0L));
        assertThrows(UnauthorizedException.class, currentUser::requireUserId);
        authenticateWith(Jwt.withTokenValue("t").subject("a@b.dz").claim("userId", "abc"));
        assertThrows(UnauthorizedException.class, currentUser::requireUserId);
    }

    @Test
    void rejectsMissingAuthentication() {
        assertThrows(UnauthorizedException.class, currentUser::requireUserId);
    }
}
