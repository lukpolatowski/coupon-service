package org.example.couponservice.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(CouponNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(CouponNotFoundException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.builder()
                        .status(404)
                        .message("Coupon not found")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(CouponAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleCouponAlreadyExists(CouponAlreadyExistsException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.builder()
                        .status(409)
                        .message("Coupon already exists")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(CouponAlreadyUsedException.class)
    public ResponseEntity<ErrorResponse> handleCouponAlreadyUsed(CouponAlreadyUsedException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.badRequest()
                .body(ErrorResponse.builder()
                        .status(400)
                        .message("Coupon already used")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(CouponLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleCouponLimitExceeded(CouponLimitExceededException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(ErrorResponse.builder()
                        .status(422)
                        .message("Coupon limit exceeded")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(InvalidCouponCountryException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCouponCountry(InvalidCouponCountryException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(ErrorResponse.builder()
                        .status(422)
                        .message("Coupon is not available for this country")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(InvalidCountryCodeException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCountryCode(InvalidCountryCodeException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.badRequest()
                .body(ErrorResponse.builder()
                        .status(400)
                        .message("Country code is invalid")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(GeolocationRequestException.class)
    public ResponseEntity<ErrorResponse> handleGeolocationRequest(GeolocationRequestException ex) {
        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ErrorResponse.builder()
                        .status(503)
                        .message("Geolocation API call failed")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(GeolocationResponseException.class)
    public ResponseEntity<ErrorResponse> handleGeolocationResponse(GeolocationResponseException ex) {
        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ErrorResponse.builder()
                        .status(502)
                        .message("Invalid geolocation response")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        log.warn(ex.getMessage());
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(fe -> errors.putIfAbsent(
                        fe.getField(),
                        fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Invalid value"
                ));
        return ResponseEntity.badRequest()
                .body(ErrorResponse.builder()
                        .status(400)
                        .message("Validation failed")
                        .timestamp(Instant.now())
                        .errors(errors)
                        .build());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.badRequest()
                .body(ErrorResponse.builder()
                        .status(400)
                        .message("Invalid request body - check field types")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn(ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.builder()
                        .status(409)
                        .message("Resource already exists")
                        .timestamp(Instant.now())
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.builder()
                        .status(500)
                        .message("Unexpected error occurred")
                        .timestamp(Instant.now())
                        .build());
    }
}
