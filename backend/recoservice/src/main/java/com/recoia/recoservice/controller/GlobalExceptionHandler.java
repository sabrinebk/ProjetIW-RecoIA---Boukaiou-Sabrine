
package com.recoia.recoservice.controller;

import com.recoia.recoservice.dto.RecommendationError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<RecommendationError> handleConnection(
            ResourceAccessException exception) {

        return error(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Service indisponible",
                "Impossible de contacter un service distant. Vérifiez que Python et les microservices sont démarrés."
        );
    }

    @ExceptionHandler(HttpStatusCodeException.class)
    public ResponseEntity<RecommendationError> handleRemoteError(
            HttpStatusCodeException exception) {

        HttpStatus status = exception.getStatusCode().value() == 401
                ? HttpStatus.UNAUTHORIZED
                : HttpStatus.BAD_GATEWAY;

        return error(
                status,
                "Erreur d'un service distant",
                "Un service appelé par Recommendation Service a refusé ou n'a pas pu traiter la requête."
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<RecommendationError> handleIllegalState(
            IllegalStateException exception) {

        return error(
                HttpStatus.BAD_GATEWAY,
                "Données indisponibles",
                exception.getMessage()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RecommendationError> handleOther(
            Exception exception) {

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erreur interne",
                "Une erreur inattendue est survenue pendant la génération des recommandations."
        );
    }

    private ResponseEntity<RecommendationError> error(
            HttpStatus status,
            String error,
            String message) {

        RecommendationError body = new RecommendationError(
                Instant.now(),
                status.value(),
                error,
                message
        );

        return ResponseEntity.status(status).body(body);
    }
}