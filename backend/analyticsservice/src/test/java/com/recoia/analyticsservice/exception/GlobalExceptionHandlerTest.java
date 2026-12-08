package com.recoia.analyticsservice.exception;

import com.recoia.analyticsservice.dto.ApiError;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsErrorsToTheRightStatus() {
        assertEquals(HttpStatus.UNAUTHORIZED, handler.unauthorized(new UnauthorizedException("x")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, handler.badRequest(new IllegalArgumentException("x")).getStatusCode());
    }

    @Test
    void constraintViolationIsA400() {
        ResponseEntity<ApiError> response =
                handler.constraintViolation(new ConstraintViolationException("invalid", Set.of()));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().status());
    }
}
