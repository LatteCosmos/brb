package com.lattecosmos.brb.web;

import com.lattecosmos.brb.dates.DateNotFoundException;
import com.lattecosmos.brb.service.NoActiveStatusException;
import com.lattecosmos.brb.service.TooManyPokesException;
import com.lattecosmos.brb.web.dto.Dtos.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Turns exceptions into small JSON errors like {"error": "..."}. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getDefaultMessage())
                .orElse("Invalid request");
        return new ApiError(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError unreadable(HttpMessageNotReadableException e) {
        return new ApiError("Request body is not valid JSON, or a value (e.g. activity) is misspelled");
    }

    @ExceptionHandler(NoActiveStatusException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError noActive(NoActiveStatusException e) {
        return new ApiError(e.getMessage());
    }

    @ExceptionHandler(DateNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError dateNotFound(DateNotFoundException e) {
        return new ApiError(e.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> statusException(ResponseStatusException e) {
        String reason = e.getReason() != null ? e.getReason() : "Something went wrong";
        return ResponseEntity.status(e.getStatusCode()).body(new ApiError(reason));
    }

    @ExceptionHandler(TooManyPokesException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ApiError tooMany(TooManyPokesException e) {
        return new ApiError(e.getMessage());
    }
}
