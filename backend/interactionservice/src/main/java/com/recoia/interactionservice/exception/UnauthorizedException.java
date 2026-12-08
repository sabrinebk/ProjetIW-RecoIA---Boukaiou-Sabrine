package com.recoia.interactionservice.exception;

/** Levée quand le JWT est absent ou ne contient pas l'identifiant numérique de l'utilisateur. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }

    public UnauthorizedException(String message, Throwable cause) {
        super(message, cause);
    }
}
