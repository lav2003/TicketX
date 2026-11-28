package com.ticketx.common;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import com.ticketx.booking.SeatLockService.LockExpiredException;
import com.ticketx.payment.PaymentConfigurationException;
import com.ticketx.booking.SeatLockService.SeatAlreadyLockedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        ApiError body = new ApiError(Instant.now(), 400, "Bad Request", "Validation failed", fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ResponseEntity<ApiError> handleEmailTaken(EmailAlreadyUsedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of(409, "Conflict", ex.getMessage()));
    }

    /** Wrong password, unknown email or disabled account: one generic message, so we never reveal which. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleBadCredentials(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of(401, "Unauthorized", "Invalid email or password"));
    }

    /** Safety net, e.g. two simultaneous registrations with the same email. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleConflict(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of(409, "Conflict", "That resource already exists or conflicts with existing data"));
    }

    /** Catalog: movie/show/venue not found, duplicate show slot, etc. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleBadArg(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of(400, "Bad Request", ex.getMessage()));
    }

    /** Booking: seat already locked or booked by another user. */
    @ExceptionHandler(SeatAlreadyLockedException.class)
    public ResponseEntity<ApiError> handleSeatLocked(SeatAlreadyLockedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of(409, "Conflict", ex.getMessage()));
    }

    /** Booking: the 10-minute lock window expired before the user confirmed. */
    @ExceptionHandler(LockExpiredException.class)
    public ResponseEntity<ApiError> handleLockExpired(LockExpiredException ex) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(ApiError.of(410, "Gone", ex.getMessage()));
    }

    @ExceptionHandler(PaymentConfigurationException.class)
    public ResponseEntity<ApiError> handlePaymentConfiguration(PaymentConfigurationException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiError.of(503, "Payment Not Configured", ex.getMessage()));
    }

    /** Payment: invalid Razorpay webhook/payment signature. */
    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ApiError> handleInvalidSignature(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of(401, "Unauthorized", ex.getMessage()));
    }
}
