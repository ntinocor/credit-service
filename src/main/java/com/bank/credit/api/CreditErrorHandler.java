package com.bank.credit.api;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;

/** Maps concurrent writes to conflict instead of silently losing a movement. */
@RestControllerAdvice
public class CreditErrorHandler {
    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse concurrentWrite() {
        return new ErrorResponse(409, "Concurrent modification; reload product before retrying", Instant.now());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<ErrorResponse> business(ResponseStatusException error) {
        return org.springframework.http.ResponseEntity.status(error.getStatusCode())
            .body(new ErrorResponse(error.getStatusCode().value(), error.getReason(), Instant.now()));
    }

    public record ErrorResponse(int status, String message, Instant timestamp) {}
}
