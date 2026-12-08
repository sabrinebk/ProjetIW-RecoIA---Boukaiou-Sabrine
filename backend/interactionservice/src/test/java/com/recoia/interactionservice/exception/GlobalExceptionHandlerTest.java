package com.recoia.interactionservice.exception;

import com.recoia.interactionservice.dto.ApiError;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsDomainErrorsToTheRightStatus() {
        assertEquals(HttpStatus.NOT_FOUND, handler.notFound(new ResourceNotFoundException("x")).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, handler.unauthorized(new UnauthorizedException("x")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, handler.badRequest(new IllegalArgumentException("x")).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                handler.conflict(new DataIntegrityViolationException("dup")).getStatusCode());
    }

    @Test
    void parameterConstraintViolationIsA400NotA500() {
        ResponseEntity<ApiError> response =
                handler.constraintViolation(new ConstraintViolationException("bookId: must be greater than 0", Set.of()));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().status());
    }
}
