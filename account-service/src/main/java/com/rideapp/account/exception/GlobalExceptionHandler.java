package com.rideapp.account.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

/** Every error leaves the API as RFC 9457 problem JSON: {"status":400,"detail":"..."}. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ProblemDetail handle(ApiException e) {
        if (e.getStatus().is5xxServerError()) {
            log.error("Request failed: {} {}", e.getStatus().value(), e.getMessage(), e);
        } else {
            log.info("Request refused: {} {}", e.getStatus().value(), e.getMessage());
        }
        return ProblemDetail.forStatusAndDetail(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handle(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        // field names and rules only; the rejected values are never logged
        log.info("Request refused: 400 invalid fields {}", e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField()).toList());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    /** Someone else changed the same row since it was read (optimistic locking). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail handle(ObjectOptimisticLockingFailureException e) {
        log.info("Request refused: 409 stale update of {}", e.getPersistentClassName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "This was changed by someone else in the meantime. Reload and try again.");
    }

    /** Another service didn't answer in time or refused the connection. */
    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail handle(ResourceAccessException e) {
        log.warn("Another service is not answering: {}", e.getClass().getSimpleName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "A service we depend on is not answering. Please try again shortly.");
    }

    /** Another service answered with an error we didn't handle where we called it. */
    @ExceptionHandler(RestClientResponseException.class)
    ProblemDetail handle(RestClientResponseException e) {
        log.warn("Another service answered {}", e.getStatusCode().value());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "A service we depend on returned an error. Please try again shortly.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail handle(MaxUploadSizeExceededException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, "The file is too large (10 MB maximum)");
    }
}
