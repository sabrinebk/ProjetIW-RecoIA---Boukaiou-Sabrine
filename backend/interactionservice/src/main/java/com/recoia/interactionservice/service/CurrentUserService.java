package com.recoia.interactionservice.service;

import com.recoia.interactionservice.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    /** Identifiant de l'utilisateur connecté, lu dans le claim numérique {@code userId} du JWT. */
    public Long requireUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new UnauthorizedException("A valid JWT authentication is required.");
        }

        // UserService émet "userId" (numérique). Son "sub" est l'email, jamais l'identifiant.
        Object rawId = jwt.getClaim("userId");
        if (rawId == null) {
            throw new UnauthorizedException("The JWT must contain the numeric userId claim emitted by User Service.");
        }

        try {
            long userId = Long.parseLong(String.valueOf(rawId));
            if (userId <= 0) {
                throw new NumberFormatException("userId must be positive");
            }
            return userId;
        } catch (NumberFormatException ex) {
            throw new UnauthorizedException(
                    "The JWT must contain the numeric userId claim emitted by User Service.", ex);
        }
    }
}
